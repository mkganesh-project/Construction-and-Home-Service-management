package com.homexa.service;

import com.homexa.dto.BookingRequestDto;
import com.homexa.entity.Booking;
import com.homexa.entity.CustomerProfile;
import com.homexa.entity.ProviderProfile;
import com.homexa.entity.Review;
import com.homexa.enums.BookingStatus;
import com.homexa.enums.NotificationType;
import com.homexa.enums.Role;
import com.homexa.exception.BookingConflictException;
import com.homexa.exception.DuplicateResourceException;
import com.homexa.exception.InvalidStateTransitionException;
import com.homexa.exception.ResourceNotFoundException;
import com.homexa.exception.UnauthorizedActionException;
import com.homexa.repository.BookingRepository;
import com.homexa.repository.CustomerProfileRepository;
import com.homexa.repository.ProviderProfileRepository;
import com.homexa.repository.ReviewRepository;
import com.homexa.repository.ServiceRepository;
import com.homexa.util.FormatUtils;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates service booking creation, conflict checks, workflow state transitions, and reviews.
 */
@Service
public class BookingService {

    private static final Set<BookingStatus> ACTIVE_SLOT_STATUSES =
            EnumSet.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.IN_PROGRESS);

    private final BookingRepository bookingRepository;
    private final CustomerProfileRepository customerRepository;
    private final ProviderProfileRepository providerRepository;
    private final ServiceRepository serviceRepository;
    private final ReviewRepository reviewRepository;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public BookingService(
            BookingRepository bookingRepository,
            CustomerProfileRepository customerRepository,
            ProviderProfileRepository providerRepository,
            ServiceRepository serviceRepository,
            ReviewRepository reviewRepository,
            NotificationService notificationService,
            ActivityLogService activityLogService) {
        this.bookingRepository = bookingRepository;
        this.customerRepository = customerRepository;
        this.providerRepository = providerRepository;
        this.serviceRepository = serviceRepository;
        this.reviewRepository = reviewRepository;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    @Transactional
    public Booking createBooking(Long customerUserId, BookingRequestDto dto) {
        CustomerProfile customer = customerRepository.findByUserId(customerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found."));
        com.homexa.entity.Service service = serviceRepository.findByIdWithDetails(dto.getServiceId())
                .orElseThrow(() -> new ResourceNotFoundException("Selected service was not found."));
        ProviderProfile provider = service.getProvider();

        if (!service.isActive() || !provider.isApproved() || !provider.getUser().isActive()) {
            throw new InvalidStateTransitionException("This service is currently unavailable for booking.");
        }
        if (dto.getScheduledDate().isBefore(LocalDate.now())) {
            throw new InvalidStateTransitionException("Booking date cannot be in the past.");
        }

        boolean slotConflict = bookingRepository.existsByProviderIdAndScheduledDateAndScheduledTimeSlotAndStatusIn(
                provider.getId(), dto.getScheduledDate(), dto.getScheduledTimeSlot(), ACTIVE_SLOT_STATUSES);
        if (slotConflict) {
            throw new BookingConflictException(
                    "The selected provider already has an active booking on " + dto.getScheduledDate()
                            + " for slot " + dto.getScheduledTimeSlot() + ". Please pick another date or slot.");
        }

        Booking booking = new Booking();
        booking.setBookingReference(FormatUtils.generateReference("HX-BK"));
        booking.setCustomer(customer);
        booking.setProvider(provider);
        booking.setService(service);
        booking.setScheduledDate(dto.getScheduledDate());
        booking.setScheduledTimeSlot(dto.getScheduledTimeSlot().trim());
        booking.setServiceAddress(dto.getServiceAddress().trim());
        booking.setCity(dto.getCity().trim());
        booking.setRequirements(dto.getRequirements() != null ? dto.getRequirements().trim() : "");
        booking.setQuotedPrice(service.getPrice());
        booking.setStatus(BookingStatus.PENDING);

        Booking saved = bookingRepository.save(booking);

        notificationService.notifyUser(
                provider.getUser(),
                "New Service Booking Request",
                customer.getUser().getFullName() + " requested " + service.getTitle()
                        + " on " + FormatUtils.formatDate(dto.getScheduledDate()) + " (" + dto.getScheduledTimeSlot() + ").",
                NotificationType.BOOKING,
                "provider/dashboard");

        activityLogService.record(
                customer.getUser(),
                "BOOKING_CREATED",
                saved.getBookingReference(),
                "Booked '" + service.getTitle() + "' with " + provider.getBusinessName()
                        + " for " + FormatUtils.formatDate(dto.getScheduledDate())
                        + " (" + dto.getScheduledTimeSlot() + ") — " + FormatUtils.formatInr(saved.getQuotedPrice()));

        return saved;
    }

    @Transactional
    public Booking transitionBookingStatus(
            Long actorUserId,
            Role actorRole,
            Long bookingId,
            BookingStatus targetStatus,
            String providerNotes) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));

        if (actorRole == Role.CUSTOMER) {
            if (!booking.getCustomer().getUser().getId().equals(actorUserId)) {
                throw new UnauthorizedActionException("You may only manage your own bookings.");
            }
            if (targetStatus != BookingStatus.CANCELLED) {
                throw new UnauthorizedActionException("Customers may only cancel bookings.");
            }
        } else if (actorRole == Role.PROVIDER) {
            if (!booking.getProvider().getUser().getId().equals(actorUserId)) {
                throw new UnauthorizedActionException("You may only update bookings assigned to you.");
            }
            if (targetStatus == BookingStatus.CANCELLED) {
                throw new UnauthorizedActionException("Providers must reject or update bookings rather than cancel.");
            }
        } else if (actorRole != Role.ADMIN) {
            throw new UnauthorizedActionException("Unauthorized role for booking update.");
        }

        if (!booking.getStatus().canTransitionTo(targetStatus)) {
            throw new InvalidStateTransitionException(
                    "Invalid booking transition from " + booking.getStatus().getDisplayName()
                            + " to " + targetStatus.getDisplayName() + ".");
        }

        booking.setStatus(targetStatus);
        if (providerNotes != null && !providerNotes.isBlank() && (actorRole == Role.PROVIDER || actorRole == Role.ADMIN)) {
            booking.setProviderNotes(providerNotes.trim());
        }
        Booking saved = bookingRepository.save(booking);

        if (actorRole == Role.PROVIDER || actorRole == Role.ADMIN) {
            notificationService.notifyUser(
                    booking.getCustomer().getUser(),
                    "Booking " + targetStatus.getDisplayName(),
                    "Your booking " + booking.getBookingReference() + " for " + booking.getService().getTitle()
                            + " is now " + targetStatus.getDisplayName() + ".",
                    NotificationType.BOOKING,
                    "customer/dashboard");
        } else {
            notificationService.notifyUser(
                    booking.getProvider().getUser(),
                    "Booking Cancelled by Customer",
                    "Booking " + booking.getBookingReference() + " was cancelled by the customer.",
                    NotificationType.BOOKING,
                    "provider/dashboard");
        }

        var actorUser = actorRole == Role.CUSTOMER
                ? booking.getCustomer().getUser()
                : booking.getProvider().getUser();
        activityLogService.record(
                actorUser.getFullName(),
                actorUser.getEmail(),
                actorRole,
                "BOOKING_" + targetStatus.name(),
                saved.getBookingReference(),
                "Updated booking " + saved.getBookingReference() + " ('" + saved.getService().getTitle()
                        + "') status to " + targetStatus.getDisplayName()
                        + (providerNotes != null && !providerNotes.isBlank() ? " — Notes: " + providerNotes.trim() : ""));
        return saved;
    }

    @Transactional
    public Review submitReview(Long customerUserId, Long bookingId, int rating, String comment) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        if (!booking.getCustomer().getUser().getId().equals(customerUserId)) {
            throw new UnauthorizedActionException("You can only review your own bookings.");
        }
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new InvalidStateTransitionException("Reviews can only be submitted after booking completion.");
        }
        if (reviewRepository.existsByBookingId(bookingId)) {
            throw new DuplicateResourceException("A review has already been submitted for this booking.");
        }

        Review review = new Review();
        review.setBooking(booking);
        review.setCustomer(booking.getCustomer());
        review.setProvider(booking.getProvider());
        review.setRating(rating);
        review.setComment(comment.trim());
        Review savedReview = reviewRepository.save(review);

        ProviderProfile provider = booking.getProvider();
        List<Review> allReviews = reviewRepository.findByProviderIdWithDetails(provider.getId());
        double avg = allReviews.stream().mapToInt(Review::getRating).average().orElse(rating);
        provider.setAverageRating(BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
        provider.setReviewCount(allReviews.size());
        providerRepository.save(provider);

        notificationService.notifyUser(
                provider.getUser(),
                "New Customer Review (" + rating + "/5)",
                booking.getCustomer().getUser().getFullName() + " rated " + booking.getService().getTitle() + ".",
                NotificationType.BOOKING,
                "provider/dashboard");

        activityLogService.record(
                booking.getCustomer().getUser(),
                "REVIEW_SUBMITTED",
                booking.getBookingReference(),
                "Rated " + provider.getBusinessName() + " " + rating + "/5 for '"
                        + booking.getService().getTitle() + "'");

        return savedReview;
    }

    @Transactional(readOnly = true)
    public List<Booking> findCustomerBookings(Long customerUserId) {
        CustomerProfile customer = customerRepository.findByUserId(customerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found."));
        return bookingRepository.findByCustomerIdWithDetails(customer.getId());
    }

    @Transactional(readOnly = true)
    public List<Booking> findProviderBookings(Long providerUserId) {
        ProviderProfile provider = providerRepository.findByUserId(providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Provider profile not found."));
        return bookingRepository.findByProviderIdWithDetails(provider.getId());
    }

    @Transactional(readOnly = true)
    public BigDecimal getProviderCompletedEarnings(Long providerUserId) {
        ProviderProfile provider = providerRepository.findByUserId(providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Provider profile not found."));
        return bookingRepository.sumProviderEarningsByStatus(provider.getId(), BookingStatus.COMPLETED);
    }

    @Transactional(readOnly = true)
    public List<Review> findCustomerReviews(Long customerUserId) {
        CustomerProfile customer = customerRepository.findByUserId(customerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found."));
        return reviewRepository.findByCustomerIdWithDetails(customer.getId());
    }
}
