package com.homexa.entity;

import com.homexa.enums.ConstructionType;
import com.homexa.enums.ProjectStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Active construction or renovation project created when a customer accepts a quotation.
 */
@Entity
@Table(name = "construction_projects")
public class ConstructionProject extends BaseEntity {

    @NotBlank
    @Column(name = "project_code", nullable = false, unique = true, length = 30)
    private String projectCode;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accepted_quotation_id", unique = true)
    private Quotation acceptedQuotation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private CustomerProfile customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contractor_id", nullable = false)
    private ProviderProfile contractor;

    @NotBlank
    @Size(max = 150)
    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "construction_type", nullable = false, length = 40)
    private ConstructionType constructionType;

    @NotNull
    @DecimalMin(value = "50.00")
    @Column(name = "area_sq_ft", nullable = false, precision = 10, scale = 2)
    private BigDecimal areaSqFt;

    @NotBlank
    @Size(max = 150)
    @Column(name = "location", nullable = false, length = 150)
    private String location;

    @NotNull
    @DecimalMin(value = "1000.00")
    @Column(name = "estimated_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal estimatedCost;

    @NotNull
    @Column(name = "expected_completion_date", nullable = false)
    private LocalDate expectedCompletionDate;

    @Size(max = 1500)
    @Column(name = "description", length = 1500)
    private String description;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProjectStatus status = ProjectStatus.PLANNING;

    @Size(max = 1000)
    @Column(name = "latest_contractor_update", length = 1000)
    private String latestContractorUpdate;

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("sequenceOrder ASC")
    private List<ProjectMilestone> milestones = new ArrayList<>();

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("expenseDate DESC")
    private List<ProjectExpense> expenses = new ArrayList<>();

    public ConstructionProject() {
    }

    public String getProjectCode() {
        return projectCode;
    }

    public void setProjectCode(String projectCode) {
        this.projectCode = projectCode;
    }

    public Quotation getAcceptedQuotation() {
        return acceptedQuotation;
    }

    public void setAcceptedQuotation(Quotation acceptedQuotation) {
        this.acceptedQuotation = acceptedQuotation;
    }

    public CustomerProfile getCustomer() {
        return customer;
    }

    public void setCustomer(CustomerProfile customer) {
        this.customer = customer;
    }

    public ProviderProfile getContractor() {
        return contractor;
    }

    public void setContractor(ProviderProfile contractor) {
        this.contractor = contractor;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public ConstructionType getConstructionType() {
        return constructionType;
    }

    public void setConstructionType(ConstructionType constructionType) {
        this.constructionType = constructionType;
    }

    public BigDecimal getAreaSqFt() {
        return areaSqFt;
    }

    public void setAreaSqFt(BigDecimal areaSqFt) {
        this.areaSqFt = areaSqFt;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public BigDecimal getEstimatedCost() {
        return estimatedCost;
    }

    public void setEstimatedCost(BigDecimal estimatedCost) {
        this.estimatedCost = estimatedCost;
    }

    public LocalDate getExpectedCompletionDate() {
        return expectedCompletionDate;
    }

    public void setExpectedCompletionDate(LocalDate expectedCompletionDate) {
        this.expectedCompletionDate = expectedCompletionDate;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public void setStatus(ProjectStatus status) {
        this.status = status;
    }

    public String getLatestContractorUpdate() {
        return latestContractorUpdate;
    }

    public void setLatestContractorUpdate(String latestContractorUpdate) {
        this.latestContractorUpdate = latestContractorUpdate;
    }

    public List<ProjectMilestone> getMilestones() {
        return milestones;
    }

    public List<ProjectExpense> getExpenses() {
        return expenses;
    }
}
