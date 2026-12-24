package com.homexa.entity;

import com.homexa.enums.QuotationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Contractor quotation response to a customer's QuotationRequest.
 */
@Entity
@Table(name = "quotations")
public class Quotation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quotation_request_id", nullable = false)
    private QuotationRequest quotationRequest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provider_id", nullable = false)
    private ProviderProfile provider;

    @NotNull(message = "Quoted amount is required")
    @DecimalMin(value = "1000.00")
    @Column(name = "quoted_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal quotedAmount;

    @Min(value = 1, message = "Completion duration must be at least 1 day")
    @Column(name = "estimated_duration_days", nullable = false)
    private int estimatedDurationDays;

    @NotBlank(message = "Proposal notes are required")
    @Size(max = 1000)
    @Column(name = "proposal_notes", nullable = false, length = 1000)
    private String proposalNotes;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private QuotationStatus status = QuotationStatus.SUBMITTED;

    public Quotation() {
    }

    public QuotationRequest getQuotationRequest() {
        return quotationRequest;
    }

    public void setQuotationRequest(QuotationRequest quotationRequest) {
        this.quotationRequest = quotationRequest;
    }

    public ProviderProfile getProvider() {
        return provider;
    }

    public void setProvider(ProviderProfile provider) {
        this.provider = provider;
    }

    public BigDecimal getQuotedAmount() {
        return quotedAmount;
    }

    public void setQuotedAmount(BigDecimal quotedAmount) {
        this.quotedAmount = quotedAmount;
    }

    public int getEstimatedDurationDays() {
        return estimatedDurationDays;
    }

    public void setEstimatedDurationDays(int estimatedDurationDays) {
        this.estimatedDurationDays = estimatedDurationDays;
    }

    public String getProposalNotes() {
        return proposalNotes;
    }

    public void setProposalNotes(String proposalNotes) {
        this.proposalNotes = proposalNotes;
    }

    public QuotationStatus getStatus() {
        return status;
    }

    public void setStatus(QuotationStatus status) {
        this.status = status;
    }
}
