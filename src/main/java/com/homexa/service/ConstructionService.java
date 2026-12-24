package com.homexa.service;

import com.homexa.dto.ProjectFinancialSummary;
import com.homexa.dto.QuotationRequestDto;
import com.homexa.entity.ConstructionProject;
import com.homexa.entity.CustomerProfile;
import com.homexa.entity.ProjectExpense;
import com.homexa.entity.ProjectMilestone;
import com.homexa.entity.ProviderProfile;
import com.homexa.entity.Quotation;
import com.homexa.entity.QuotationRequest;
import com.homexa.enums.MilestoneStatus;
import com.homexa.enums.NotificationType;
import com.homexa.enums.ProjectStatus;
import com.homexa.enums.QuotationRequestStatus;
import com.homexa.enums.QuotationStatus;
import com.homexa.enums.Role;
import com.homexa.exception.DuplicateResourceException;
import com.homexa.exception.InvalidStateTransitionException;
import com.homexa.exception.ResourceNotFoundException;
import com.homexa.exception.UnauthorizedActionException;
import com.homexa.repository.ConstructionProjectRepository;
import com.homexa.repository.CustomerProfileRepository;
import com.homexa.repository.ProjectExpenseRepository;
import com.homexa.repository.ProjectMilestoneRepository;
import com.homexa.repository.ProviderProfileRepository;
import com.homexa.repository.QuotationRepository;
import com.homexa.repository.QuotationRequestRepository;
import com.homexa.util.FormatUtils;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for construction quotation requests, contractor bids, project creation,
 * 8-stage milestone tracking, and expenditure calculations.
 */
@Service
public class ConstructionService {

    private static final List<String> STANDARD_MILESTONES = List.of(
            "Site inspection",
            "Planning and design",
            "Foundation",
            "Structural construction",
            "Electrical and plumbing",
            "Interior and finishing",
            "Final inspection",
            "Project completion");

    private final QuotationRequestRepository requestRepository;
    private final QuotationRepository quotationRepository;
    private final ConstructionProjectRepository projectRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final ProjectExpenseRepository expenseRepository;
    private final CustomerProfileRepository customerRepository;
    private final ProviderProfileRepository providerRepository;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public ConstructionService(
            QuotationRequestRepository requestRepository,
            QuotationRepository quotationRepository,
            ConstructionProjectRepository projectRepository,
            ProjectMilestoneRepository milestoneRepository,
            ProjectExpenseRepository expenseRepository,
            CustomerProfileRepository customerRepository,
            ProviderProfileRepository providerRepository,
            NotificationService notificationService,
            ActivityLogService activityLogService) {
        this.requestRepository = requestRepository;
        this.quotationRepository = quotationRepository;
        this.projectRepository = projectRepository;
        this.milestoneRepository = milestoneRepository;
        this.expenseRepository = expenseRepository;
        this.customerRepository = customerRepository;
        this.providerRepository = providerRepository;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    @Transactional
    public QuotationRequest createQuotationRequest(Long customerUserId, QuotationRequestDto dto) {
        CustomerProfile customer = customerRepository.findByUserId(customerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found."));

        if (dto.getExpectedCompletionDate().isBefore(LocalDate.now())) {
            throw new InvalidStateTransitionException("Expected completion date must be in the future.");
        }

        QuotationRequest request = new QuotationRequest();
        request.setRequestReference(FormatUtils.generateReference("HX-QR"));
        request.setCustomer(customer);
        request.setProjectTitle(dto.getProjectTitle().trim());
        request.setConstructionType(dto.getConstructionType());
        request.setAreaSqFt(dto.getAreaSqFt());
        request.setProjectLocation(dto.getProjectLocation().trim());
        request.setEstimatedBudget(dto.getEstimatedBudget());
        request.setExpectedCompletionDate(dto.getExpectedCompletionDate());
        request.setDescription(dto.getDescription().trim());
        request.setStatus(QuotationRequestStatus.OPEN);

        QuotationRequest saved = requestRepository.save(request);

        providerRepository.findAllApprovedActive().stream()
                .filter(ProviderProfile::isOffersConstruction)
                .forEach(contractor -> notificationService.notifyUser(
                        contractor.getUser(),
                        "New Construction Quotation Request",
                        saved.getProjectTitle() + " (" + saved.getAreaSqFt() + " sq.ft, " + saved.getProjectLocation() + ")",
                        NotificationType.QUOTATION,
                        "provider/dashboard"));

        activityLogService.record(
                customer.getUser(),
                "QUOTATION_REQUESTED",
                saved.getRequestReference(),
                "Submitted construction quotation request '" + saved.getProjectTitle()
                        + "' (" + saved.getAreaSqFt() + " sq.ft, " + saved.getProjectLocation() + ")");

        return saved;
    }

    @Transactional
    public Quotation submitQuotation(
            Long providerUserId,
            Long quotationRequestId,
            BigDecimal quotedAmount,
            int estimatedDurationDays,
            String proposalNotes) {
        ProviderProfile provider = providerRepository.findByUserId(providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Provider profile not found."));
        if (!provider.isApproved()) {
            throw new UnauthorizedActionException("Your provider account must be approved before submitting quotations.");
        }

        QuotationRequest request = requestRepository.findByIdWithDetails(quotationRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation request not found."));
        if (request.getStatus() == QuotationRequestStatus.AWARDED || request.getStatus() == QuotationRequestStatus.CLOSED) {
            throw new InvalidStateTransitionException("This quotation request is no longer accepting bids.");
        }
        if (quotationRepository.existsByQuotationRequestIdAndProviderId(quotationRequestId, provider.getId())) {
            throw new DuplicateResourceException("You have already submitted a quotation for this request.");
        }

        Quotation quotation = new Quotation();
        quotation.setQuotationRequest(request);
        quotation.setProvider(provider);
        quotation.setQuotedAmount(quotedAmount);
        quotation.setEstimatedDurationDays(estimatedDurationDays);
        quotation.setProposalNotes(proposalNotes.trim());
        quotation.setStatus(QuotationStatus.SUBMITTED);

        Quotation saved = quotationRepository.save(quotation);
        request.getQuotations().add(saved);
        request.setStatus(QuotationRequestStatus.QUOTED);
        requestRepository.save(request);

        notificationService.notifyUser(
                request.getCustomer().getUser(),
                "New Quotation Received",
                provider.getBusinessName() + " quoted " + FormatUtils.formatInr(quotedAmount)
                        + " for " + request.getProjectTitle() + ".",
                NotificationType.QUOTATION,
                "customer/dashboard");

        activityLogService.record(
                provider.getUser(),
                "QUOTATION_SUBMITTED",
                request.getRequestReference(),
                provider.getBusinessName() + " quoted " + FormatUtils.formatInr(quotedAmount)
                        + " (" + estimatedDurationDays + " days) for '" + request.getProjectTitle() + "'");

        return saved;
    }

    @Transactional
    public ConstructionProject acceptQuotation(Long customerUserId, Long quotationId) {
        Quotation accepted = quotationRepository.findByIdWithDetails(quotationId)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation not found."));
        QuotationRequest request = requestRepository.findByIdWithDetails(accepted.getQuotationRequest().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Quotation request not found."));

        if (!request.getCustomer().getUser().getId().equals(customerUserId)) {
            throw new UnauthorizedActionException("You may only accept quotations for your own project requests.");
        }
        if (request.getStatus() == QuotationRequestStatus.AWARDED) {
            throw new InvalidStateTransitionException("A quotation has already been accepted for this request.");
        }

        List<Quotation> siblings = quotationRepository.findByQuotationRequestId(request.getId());
        for (Quotation sibling : siblings) {
            if (sibling.getId().equals(accepted.getId())) {
                sibling.setStatus(QuotationStatus.ACCEPTED);
            } else {
                sibling.setStatus(QuotationStatus.REJECTED);
            }
            quotationRepository.save(sibling);
        }

        request.setStatus(QuotationRequestStatus.AWARDED);
        requestRepository.save(request);

        ConstructionProject project = new ConstructionProject();
        project.setProjectCode(FormatUtils.generateReference("HX-PRJ"));
        project.setAcceptedQuotation(accepted);
        project.setCustomer(request.getCustomer());
        project.setContractor(accepted.getProvider());
        project.setTitle(request.getProjectTitle());
        project.setConstructionType(request.getConstructionType());
        project.setAreaSqFt(request.getAreaSqFt());
        project.setLocation(request.getProjectLocation());
        project.setEstimatedCost(accepted.getQuotedAmount());
        project.setExpectedCompletionDate(LocalDate.now().plusDays(accepted.getEstimatedDurationDays()));
        project.setDescription(request.getDescription());
        project.setStatus(ProjectStatus.PLANNING);
        project.setLatestContractorUpdate("Quotation accepted. Project workspace initialized with 8 construction milestones.");

        ConstructionProject savedProject = projectRepository.save(project);

        LocalDate today = LocalDate.now();
        int stepDays = Math.max(3, accepted.getEstimatedDurationDays() / STANDARD_MILESTONES.size());
        for (int i = 0; i < STANDARD_MILESTONES.size(); i++) {
            String title = STANDARD_MILESTONES.get(i);
            ProjectMilestone milestone = new ProjectMilestone(
                    savedProject,
                    i + 1,
                    title,
                    "Phase " + (i + 1) + ": " + title + " execution and quality sign-off.",
                    today.plusDays((long) (i + 1) * stepDays));
            milestoneRepository.save(milestone);
        }

        notificationService.notifyUser(
                accepted.getProvider().getUser(),
                "Quotation Accepted — Project Started",
                request.getCustomer().getUser().getFullName() + " accepted your quotation for "
                        + savedProject.getTitle() + " (" + savedProject.getProjectCode() + ").",
                NotificationType.PROJECT,
                "provider/dashboard");

        activityLogService.record(
                request.getCustomer().getUser(),
                "PROJECT_CREATED",
                savedProject.getProjectCode(),
                "Accepted quotation from " + accepted.getProvider().getBusinessName()
                        + " (" + FormatUtils.formatInr(savedProject.getEstimatedCost())
                        + ") and launched construction project '" + savedProject.getTitle() + "'");

        return savedProject;
    }

    @Transactional
    public ProjectMilestone updateMilestone(
            Long actorUserId,
            Role actorRole,
            Long milestoneId,
            MilestoneStatus status,
            String contractorNotes,
            String projectUpdateMessage) {
        ProjectMilestone milestone = milestoneRepository.findByIdWithProjectDetails(milestoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Project milestone not found."));
        ConstructionProject project = milestone.getProject();

        if (actorRole == Role.PROVIDER && !project.getContractor().getUser().getId().equals(actorUserId)) {
            throw new UnauthorizedActionException("Only the assigned contractor can update milestones.");
        } else if (actorRole != Role.PROVIDER && actorRole != Role.ADMIN) {
            throw new UnauthorizedActionException("Customers cannot modify contractor milestone status.");
        }

        milestone.setStatus(status);
        milestone.setCompletedDate(status == MilestoneStatus.COMPLETED ? LocalDate.now() : null);
        if (contractorNotes != null && !contractorNotes.isBlank()) {
            milestone.setContractorNotes(contractorNotes.trim());
        }
        ProjectMilestone savedMilestone = milestoneRepository.save(milestone);

        List<ProjectMilestone> allMilestones = milestoneRepository.findByProjectIdOrderBySequenceOrderAsc(project.getId());
        boolean allCompleted = !allMilestones.isEmpty()
                && allMilestones.stream().allMatch(m -> m.getStatus() == MilestoneStatus.COMPLETED);
        boolean anyStarted = allMilestones.stream().anyMatch(m -> m.getStatus() != MilestoneStatus.PENDING);

        if (allCompleted) {
            project.setStatus(ProjectStatus.COMPLETED);
        } else if (anyStarted) {
            project.setStatus(ProjectStatus.IN_PROGRESS);
        } else {
            project.setStatus(ProjectStatus.PLANNING);
        }

        if (projectUpdateMessage != null && !projectUpdateMessage.isBlank()) {
            project.setLatestContractorUpdate(projectUpdateMessage.trim());
        } else {
            project.setLatestContractorUpdate(
                    "Milestone '" + milestone.getTitle() + "' marked as " + status.getDisplayName() + ".");
        }
        projectRepository.save(project);

        notificationService.notifyUser(
                project.getCustomer().getUser(),
                "Project Milestone Updated",
                project.getTitle() + " — '" + milestone.getTitle() + "' is now " + status.getDisplayName() + ".",
                NotificationType.PROJECT,
                "customer/dashboard");

        var actor = actorRole == Role.PROVIDER
                ? project.getContractor().getUser()
                : project.getCustomer().getUser();
        activityLogService.record(
                actor.getFullName(),
                actor.getEmail(),
                actorRole,
                "MILESTONE_UPDATED",
                project.getProjectCode(),
                "Updated milestone '" + milestone.getTitle() + "' to " + status.getDisplayName()
                        + " on project '" + project.getTitle() + "'");

        return savedMilestone;
    }

    @Transactional
    public ProjectExpense addProjectExpense(
            Long actorUserId,
            Role actorRole,
            Long projectId,
            String title,
            String category,
            BigDecimal amount,
            LocalDate expenseDate,
            String notes) {
        ConstructionProject project = projectRepository.findByIdWithDetails(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Construction project not found."));

        boolean isOwnerCustomer = project.getCustomer().getUser().getId().equals(actorUserId);
        boolean isAssignedContractor = project.getContractor().getUser().getId().equals(actorUserId);
        if (actorRole != Role.ADMIN && !isOwnerCustomer && !isAssignedContractor) {
            throw new UnauthorizedActionException("You are not authorized to log expenses for this project.");
        }

        ProjectExpense expense = new ProjectExpense(
                project,
                title.trim(),
                category.trim(),
                amount,
                expenseDate != null ? expenseDate : LocalDate.now(),
                notes != null ? notes.trim() : "");
        ProjectExpense savedExpense = expenseRepository.save(expense);
        var expActor = isAssignedContractor ? project.getContractor().getUser() : project.getCustomer().getUser();
        activityLogService.record(
                expActor.getFullName(),
                expActor.getEmail(),
                actorRole,
                "EXPENSE_RECORDED",
                project.getProjectCode(),
                "Recorded " + category.trim() + " expense '" + title.trim() + "' ("
                        + FormatUtils.formatInr(amount) + ") on project '" + project.getTitle() + "'");
        return savedExpense;
    }

    @Transactional(readOnly = true)
    public ProjectFinancialSummary calculateProjectSummary(Long projectId) {
        ConstructionProject project = projectRepository.findByIdWithDetails(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Construction project not found."));

        List<ProjectMilestone> milestones = milestoneRepository.findByProjectIdOrderBySequenceOrderAsc(projectId);
        long totalMilestones = milestones.size();
        long completedMilestones = milestones.stream()
                .filter(m -> m.getStatus() == MilestoneStatus.COMPLETED)
                .count();
        long inProgressMilestones = milestones.stream()
                .filter(m -> m.getStatus() == MilestoneStatus.IN_PROGRESS)
                .count();

        int completionPercentage = 0;
        if (totalMilestones > 0) {
            double weighted = completedMilestones + (inProgressMilestones * 0.4);
            completionPercentage = (int) Math.min(100, Math.round((weighted * 100.0) / totalMilestones));
            if (completedMilestones == totalMilestones) {
                completionPercentage = 100;
            }
        }

        BigDecimal totalExpenditure = expenseRepository.sumByProjectId(projectId);
        if (totalExpenditure == null) {
            totalExpenditure = BigDecimal.ZERO;
        }
        BigDecimal remainingBudget = project.getEstimatedCost().subtract(totalExpenditure);

        return new ProjectFinancialSummary(
                project.getEstimatedCost(),
                totalExpenditure,
                remainingBudget,
                completionPercentage,
                completedMilestones,
                totalMilestones);
    }

    @Transactional(readOnly = true)
    public List<QuotationRequest> findCustomerQuotationRequests(Long customerUserId) {
        CustomerProfile customer = customerRepository.findByUserId(customerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found."));
        return requestRepository.findByCustomerIdWithQuotations(customer.getId());
    }

    @Transactional(readOnly = true)
    public List<QuotationRequest> findOpenQuotationRequests() {
        return requestRepository.findByStatusInWithDetails(
                List.of(QuotationRequestStatus.OPEN, QuotationRequestStatus.QUOTED));
    }

    @Transactional(readOnly = true)
    public List<Quotation> findProviderQuotations(Long providerUserId) {
        ProviderProfile provider = providerRepository.findByUserId(providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Provider profile not found."));
        return quotationRepository.findByProviderIdWithDetails(provider.getId());
    }

    @Transactional(readOnly = true)
    public List<ConstructionProject> findCustomerProjects(Long customerUserId) {
        CustomerProfile customer = customerRepository.findByUserId(customerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found."));
        return projectRepository.findByCustomerIdWithDetails(customer.getId());
    }

    @Transactional(readOnly = true)
    public List<ConstructionProject> findContractorProjects(Long providerUserId) {
        ProviderProfile provider = providerRepository.findByUserId(providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Provider profile not found."));
        return projectRepository.findByContractorIdWithDetails(provider.getId());
    }

    @Transactional(readOnly = true)
    public List<ProjectMilestone> findProjectMilestones(Long projectId) {
        return milestoneRepository.findByProjectIdOrderBySequenceOrderAsc(projectId);
    }

    @Transactional(readOnly = true)
    public List<ProjectExpense> findProjectExpenses(Long projectId) {
        return expenseRepository.findByProjectIdOrderByExpenseDateDescCreatedAtDesc(projectId);
    }
}
