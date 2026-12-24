package com.homexa.dto;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Live aggregated statistics displayed on the administrator dashboard.
 */
public record AdminDashboardStats(
        long totalCustomers,
        long totalProviders,
        long approvedProviders,
        long pendingApprovals,
        long totalBookings,
        long completedBookings,
        long pendingBookings,
        long activeConstructionProjects,
        BigDecimal platformBookingValue,
        BigDecimal completedBookingValue,
        Map<String, Long> bookingsByCategory,
        Map<String, Long> bookingsByStatus) {
}
