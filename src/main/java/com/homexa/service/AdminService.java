package com.homexa.service;

import com.homexa.dto.AdminDashboardStats;
import com.homexa.entity.Booking;
import com.homexa.entity.ConstructionProject;
import com.homexa.entity.ProviderProfile;
import com.homexa.entity.User;
import com.homexa.enums.BookingStatus;
import com.homexa.enums.NotificationType;
import com.homexa.enums.ProjectStatus;
import com.homexa.enums.Role;
import com.homexa.exception.ResourceNotFoundException;
import com.homexa.repository.BookingRepository;
import com.homexa.repository.ConstructionProjectRepository;
import com.homexa.repository.ProviderProfileRepository;
import com.homexa.repository.UserRepository;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Administrative management and platform-wide analytics backed by Spring Data JPA and JDBC.
 */
@Service
public class AdminService {

    private final UserRepository userRepository;
    private final ProviderProfileRepository providerRepository;
    private final BookingRepository bookingRepository;
    private final ConstructionProjectRepository projectRepository;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;
    private final JdbcTemplate jdbcTemplate;

    public AdminService(
            UserRepository userRepository,
            ProviderProfileRepository providerRepository,
            BookingRepository bookingRepository,
            ConstructionProjectRepository projectRepository,
            NotificationService notificationService,
            ActivityLogService activityLogService,
            JdbcTemplate jdbcTemplate) {
        this.userRepository = userRepository;
        this.providerRepository = providerRepository;
        this.bookingRepository = bookingRepository;
        this.projectRepository = projectRepository;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public AdminDashboardStats getDashboardStats() {
        long totalCustomers = userRepository.countByRole(Role.CUSTOMER);
        long totalProviders = userRepository.countByRole(Role.PROVIDER);
        long approvedProviders = providerRepository.countByApprovedTrue();
        long pendingApprovals = providerRepository.countByApprovedFalse();
        long totalBookings = bookingRepository.count();
        long completedBookings = bookingRepository.countByStatus(BookingStatus.COMPLETED);
        long pendingBookings = bookingRepository.countByStatus(BookingStatus.PENDING);
        long activeProjects = projectRepository.countByStatusIn(
                List.of(ProjectStatus.PLANNING, ProjectStatus.IN_PROGRESS, ProjectStatus.ON_HOLD));

        BigDecimal platformBookingValue = bookingRepository.sumActivePlatformBookingValue();
        BigDecimal completedBookingValue = bookingRepository.sumQuotedPriceByStatus(BookingStatus.COMPLETED);

        Map<String, Long> bookingsByCategory = new LinkedHashMap<>();
        jdbcTemplate.query(
                """
                SELECT sc.name AS category_name, COUNT(b.id) AS total_count
                FROM service_categories sc
                LEFT JOIN services s ON s.category_id = sc.id
                LEFT JOIN bookings b ON b.service_id = s.id
                GROUP BY sc.name
                ORDER BY total_count DESC, sc.name ASC
                """,
                rs -> {
                    bookingsByCategory.put(rs.getString("category_name"), rs.getLong("total_count"));
                });

        Map<String, Long> bookingsByStatus = new LinkedHashMap<>();
        for (BookingStatus status : BookingStatus.values()) {
            bookingsByStatus.put(status.getDisplayName(), bookingRepository.countByStatus(status));
        }

        return new AdminDashboardStats(
                totalCustomers,
                totalProviders,
                approvedProviders,
                pendingApprovals,
                totalBookings,
                completedBookings,
                pendingBookings,
                activeProjects,
                platformBookingValue != null ? platformBookingValue : BigDecimal.ZERO,
                completedBookingValue != null ? completedBookingValue : BigDecimal.ZERO,
                bookingsByCategory,
                bookingsByStatus);
    }

    @Transactional(readOnly = true)
    public List<User> findAllUsers() {
        return userRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<ProviderProfile> findAllProviders() {
        return providerRepository.findAllWithUser();
    }

    @Transactional(readOnly = true)
    public List<Booking> findAllBookings() {
        return bookingRepository.findAllWithDetails();
    }

    @Transactional(readOnly = true)
    public List<ConstructionProject> findAllProjects() {
        return projectRepository.findAllWithDetails();
    }

    @Transactional
    public ProviderProfile setProviderApproval(Long providerId, boolean approved) {
        ProviderProfile provider = providerRepository.findByIdWithUser(providerId)
                .orElseThrow(() -> new ResourceNotFoundException("Provider not found."));
        provider.setApproved(approved);
        ProviderProfile saved = providerRepository.save(provider);

        notificationService.notifyUser(
                provider.getUser(),
                approved ? "Provider Profile Approved" : "Provider Approval Revoked",
                approved
                        ? "Your Homexa provider profile is now live in the marketplace."
                        : "Your Homexa provider profile visibility has been paused by an administrator.",
                NotificationType.SYSTEM,
                "provider/dashboard");

        activityLogService.record(
                "Administrator",
                "admin@homexa.demo",
                Role.ADMIN,
                approved ? "PROVIDER_APPROVED" : "PROVIDER_PAUSED",
                provider.getBusinessName(),
                (approved ? "Approved" : "Paused") + " provider listing for " + provider.getBusinessName()
                        + " (" + provider.getLocation() + ")");
        return saved;
    }

    @Transactional
    public User setUserActive(Long userId, boolean active) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        user.setActive(active);
        User saved = userRepository.save(user);
        activityLogService.record(
                "Administrator",
                "admin@homexa.demo",
                Role.ADMIN,
                active ? "USER_ACTIVATED" : "USER_SUSPENDED",
                saved.getEmail(),
                (active ? "Activated" : "Suspended") + " account for " + saved.getFullName() + " (" + saved.getRole().getDisplayName() + ")");
        return saved;
    }
}
