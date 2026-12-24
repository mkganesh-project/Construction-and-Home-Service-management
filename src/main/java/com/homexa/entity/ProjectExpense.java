package com.homexa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Recorded expenditure line item associated with a ConstructionProject.
 */
@Entity
@Table(name = "project_expenses")
public class ProjectExpense extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private ConstructionProject project;

    @NotBlank(message = "Expense title is required")
    @Size(max = 120)
    @Column(name = "title", nullable = false, length = 120)
    private String title;

    @NotBlank(message = "Expense category is required")
    @Size(max = 60)
    @Column(name = "category", nullable = false, length = 60)
    private String category;

    @NotNull(message = "Expense amount is required")
    @DecimalMin(value = "1.00")
    @Column(name = "amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @NotNull(message = "Expense date is required")
    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Size(max = 400)
    @Column(name = "notes", length = 400)
    private String notes;

    public ProjectExpense() {
    }

    public ProjectExpense(ConstructionProject project, String title, String category, BigDecimal amount, LocalDate expenseDate, String notes) {
        this.project = project;
        this.title = title;
        this.category = category;
        this.amount = amount;
        this.expenseDate = expenseDate;
        this.notes = notes;
    }

    public ConstructionProject getProject() {
        return project;
    }

    public void setProject(ConstructionProject project) {
        this.project = project;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public void setExpenseDate(LocalDate expenseDate) {
        this.expenseDate = expenseDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
