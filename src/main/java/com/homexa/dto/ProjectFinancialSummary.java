package com.homexa.dto;

import java.math.BigDecimal;

/**
 * Calculated summary of construction project progress and financial status.
 */
public record ProjectFinancialSummary(
        BigDecimal estimatedCost,
        BigDecimal totalExpenditure,
        BigDecimal remainingBudget,
        int completionPercentage,
        long completedMilestones,
        long totalMilestones) {
}
