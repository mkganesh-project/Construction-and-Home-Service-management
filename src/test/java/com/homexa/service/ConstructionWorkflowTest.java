package com.homexa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.homexa.dto.ProjectFinancialSummary;
import com.homexa.dto.QuotationRequestDto;
import com.homexa.dto.RegistrationRequest;
import com.homexa.entity.ConstructionProject;
import com.homexa.entity.ProjectMilestone;
import com.homexa.entity.ProviderProfile;
import com.homexa.entity.Quotation;
import com.homexa.entity.QuotationRequest;
import com.homexa.entity.User;
import com.homexa.enums.ConstructionType;
import com.homexa.enums.MilestoneStatus;
import com.homexa.enums.ProjectStatus;
import com.homexa.enums.QuotationStatus;
import com.homexa.enums.Role;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration tests verifying quotation acceptance, 8-stage milestone progress,
 * and remaining budget calculation.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ConstructionWorkflowTest {

    @Autowired
    private UserService userService;

    @Autowired
    private AdminService adminService;

    @Autowired
    private ConstructionService constructionService;

    @Test
    void quotationAcceptanceCreatesEightMilestonesAndComputesFinancials() {
        User customer = registerUser("const.cust@homexa.in", Role.CUSTOMER);
        User contractor1 = registerUser("const.pro1@homexa.in", Role.PROVIDER);
        User contractor2 = registerUser("const.pro2@homexa.in", Role.PROVIDER);

        ProviderProfile p1 = userService.getProviderProfileByUserId(contractor1.getId());
        ProviderProfile p2 = userService.getProviderProfileByUserId(contractor2.getId());
        adminService.setProviderApproval(p1.getId(), true);
        adminService.setProviderApproval(p2.getId(), true);

        QuotationRequestDto reqDto = new QuotationRequestDto();
        reqDto.setProjectTitle("Villa Renovation Phase 1");
        reqDto.setConstructionType(ConstructionType.HOME_RENOVATION);
        reqDto.setAreaSqFt(new BigDecimal("1500.00"));
        reqDto.setProjectLocation("Pune");
        reqDto.setEstimatedBudget(new BigDecimal("1000000.00"));
        reqDto.setExpectedCompletionDate(LocalDate.now().plusMonths(4));
        reqDto.setDescription("Structural upgrade and modular interior finishing");

        QuotationRequest qr = constructionService.createQuotationRequest(customer.getId(), reqDto);

        Quotation q1 = constructionService.submitQuotation(
                contractor1.getId(), qr.getId(), new BigDecimal("920000.00"), 90, "Turnkey execution");
        Quotation q2 = constructionService.submitQuotation(
                contractor2.getId(), qr.getId(), new BigDecimal("980000.00"), 100, "Alternative bid");

        ConstructionProject project = constructionService.acceptQuotation(customer.getId(), q1.getId());
        assertEquals(ProjectStatus.PLANNING, project.getStatus());

        List<ProjectMilestone> milestones = constructionService.findProjectMilestones(project.getId());
        assertEquals(8, milestones.size());
        assertEquals("Site inspection", milestones.get(0).getTitle());
        assertEquals("Project completion", milestones.get(7).getTitle());

        // Sibling quotation must be rejected
        Quotation refreshedQ2 = constructionService.findProviderQuotations(contractor2.getId()).get(0);
        assertEquals(QuotationStatus.REJECTED, refreshedQ2.getStatus());

        // Complete 4 of 8 milestones => 50%
        for (int i = 0; i < 4; i++) {
            constructionService.updateMilestone(
                    contractor1.getId(), Role.PROVIDER, milestones.get(i).getId(),
                    MilestoneStatus.COMPLETED, "Verified stage " + (i + 1), "Stage completed");
        }

        // Record ₹2,20,000 in expenses => remaining budget ₹7,00,000
        constructionService.addProjectExpense(
                contractor1.getId(), Role.PROVIDER, project.getId(),
                "Steel & Cement", "Materials", new BigDecimal("220000.00"), LocalDate.now(), "Batch 1");

        ProjectFinancialSummary summary = constructionService.calculateProjectSummary(project.getId());
        assertEquals(50, summary.completionPercentage());
        assertEquals(4L, summary.completedMilestones());
        assertEquals(0, new BigDecimal("220000.00").compareTo(summary.totalExpenditure()));
        assertEquals(0, new BigDecimal("700000.00").compareTo(summary.remainingBudget()));
    }

    private User registerUser(String email, Role role) {
        RegistrationRequest r = new RegistrationRequest();
        r.setFullName("Test User");
        r.setEmail(email);
        r.setPassword("Secret@123");
        r.setPhone("9876543210");
        r.setCity("Pune");
        r.setBusinessName("BuildPro Contractors");
        r.setSpecialization("Civil Construction");
        r.setOffersConstruction(true);
        r.setRole(role);
        return userService.register(r);
    }
}
