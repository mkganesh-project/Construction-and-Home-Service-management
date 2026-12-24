package com.homexa.entity;

import com.homexa.enums.ConstructionType;
import com.homexa.enums.QuotationRequestStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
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
 * Customer request for construction or renovation quotations from contractors.
 */
@Entity
@Table(name = "quotation_requests")
public class QuotationRequest extends BaseEntity {

    @NotBlank
    @Column(name = "request_reference", nullable = false, unique = true, length = 30)
    private String requestReference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private CustomerProfile customer;

    @NotBlank(message = "Project title is required")
    @Size(max = 150)
    @Column(name = "project_title", nullable = false, length = 150)
    private String projectTitle;

    @NotNull(message = "Construction type is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "construction_type", nullable = false, length = 40)
    private ConstructionType constructionType;

    @NotNull(message = "Plot or building area is required")
    @DecimalMin(value = "50.00", message = "Area must be at least 50 sq.ft")
    @Column(name = "area_sq_ft", nullable = false, precision = 10, scale = 2)
    private BigDecimal areaSqFt;

    @NotBlank(message = "Project location is required")
    @Size(max = 150)
    @Column(name = "project_location", nullable = false, length = 150)
    private String projectLocation;

    @NotNull(message = "Estimated budget is required")
    @DecimalMin(value = "5000.00", message = "Budget must be at least ₹5,000")
    @Column(name = "estimated_budget", nullable = false, precision = 14, scale = 2)
    private BigDecimal estimatedBudget;

    @NotNull(message = "Expected completion date is required")
    @Column(name = "expected_completion_date", nullable = false)
    private LocalDate expectedCompletionDate;

    @NotBlank(message = "Project description is required")
    @Size(max = 1500)
    @Column(name = "description", nullable = false, length = 1500)
    private String description;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private QuotationRequestStatus status = QuotationRequestStatus.OPEN;

    @OneToMany(mappedBy = "quotationRequest", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Quotation> quotations = new ArrayList<>();

    public QuotationRequest() {
    }

    public String getRequestReference() {
        return requestReference;
    }

    public void setRequestReference(String requestReference) {
        this.requestReference = requestReference;
    }

    public CustomerProfile getCustomer() {
        return customer;
    }

    public void setCustomer(CustomerProfile customer) {
        this.customer = customer;
    }

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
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

    public String getProjectLocation() {
        return projectLocation;
    }

    public void setProjectLocation(String projectLocation) {
        this.projectLocation = projectLocation;
    }

    public BigDecimal getEstimatedBudget() {
        return estimatedBudget;
    }

    public void setEstimatedBudget(BigDecimal estimatedBudget) {
        this.estimatedBudget = estimatedBudget;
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

    public QuotationRequestStatus getStatus() {
        return status;
    }

    public void setStatus(QuotationRequestStatus status) {
        this.status = status;
    }

    public List<Quotation> getQuotations() {
        return quotations;
    }
}
