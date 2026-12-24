package com.homexa.dto;

import com.homexa.enums.ConstructionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Payload for submitting a residential construction or renovation quotation request.
 */
public class QuotationRequestDto {

    @NotBlank(message = "Project title is required")
    @Size(max = 150)
    private String projectTitle;

    @NotNull(message = "Construction type is required")
    private ConstructionType constructionType;

    @NotNull(message = "Area in sq.ft is required")
    @DecimalMin(value = "50.00", message = "Minimum area is 50 sq.ft")
    private BigDecimal areaSqFt;

    @NotBlank(message = "Project location is required")
    @Size(max = 150)
    private String projectLocation;

    @NotNull(message = "Estimated budget is required")
    @DecimalMin(value = "5000.00", message = "Minimum budget is ₹5,000")
    private BigDecimal estimatedBudget;

    @NotNull(message = "Expected completion date is required")
    private LocalDate expectedCompletionDate;

    @NotBlank(message = "Project description is required")
    @Size(max = 1500)
    private String description;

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
}
