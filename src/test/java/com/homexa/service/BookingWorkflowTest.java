package com.homexa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.homexa.dto.BookingRequestDto;
import com.homexa.dto.RegistrationRequest;
import com.homexa.entity.Booking;
import com.homexa.entity.ProviderProfile;
import com.homexa.entity.Service;
import com.homexa.entity.ServiceCategory;
import com.homexa.entity.User;
import com.homexa.enums.BookingStatus;
import com.homexa.enums.Role;
import com.homexa.exception.BookingConflictException;
import com.homexa.exception.InvalidStateTransitionException;
import com.homexa.exception.UnauthorizedActionException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration tests verifying service booking lifecycle, conflict guards, and review ratings.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BookingWorkflowTest {

    @Autowired
    private UserService userService;

    @Autowired
    private CatalogService catalogService;

    @Autowired
    private AdminService adminService;

    @Autowired
    private BookingService bookingService;

    @Test
    void bookingLifecycleConflictGuardAndReviewUpdate() {
        User customer = registerCustomer("test.cust@homexa.in");
        User otherCustomer = registerCustomer("other.cust@homexa.in");
        User providerUser = registerProvider("test.pro@homexa.in", true);

        ProviderProfile provider = userService.getProviderProfileByUserId(providerUser.getId());
        adminService.setProviderApproval(provider.getId(), true);

        ServiceCategory category = catalogService.createCategory("Test Plumbing", "Test plumbing services", "WRENCH", false);
        Service service = catalogService.saveProviderService(
                providerUser.getId(), null, category.getId(),
                "Pipe Leak Inspection", "Pressure test and valve replacement",
                new BigDecimal("799.00"), "per visit", 2);

        LocalDate tomorrow = LocalDate.now().plusDays(1);
        BookingRequestDto req = new BookingRequestDto();
        req.setServiceId(service.getId());
        req.setScheduledDate(tomorrow);
        req.setScheduledTimeSlot("10:00 AM - 12:00 PM");
        req.setServiceAddress("12 MG Road");
        req.setCity("Bengaluru");
        req.setRequirements("Bathroom mixer leak");

        Booking created = bookingService.createBooking(customer.getId(), req);
        assertNotNull(created.getBookingReference());
        assertEquals(BookingStatus.PENDING, created.getStatus());

        // Same provider, date, and slot must fail with BookingConflictException
        assertThrows(BookingConflictException.class, () -> bookingService.createBooking(otherCustomer.getId(), req));

        // Invalid direct jump PENDING -> COMPLETED must fail
        assertThrows(InvalidStateTransitionException.class, () ->
                bookingService.transitionBookingStatus(providerUser.getId(), Role.PROVIDER, created.getId(), BookingStatus.COMPLETED, null));

        // Unauthorized customer cannot cancel someone else's booking
        assertThrows(UnauthorizedActionException.class, () ->
                bookingService.transitionBookingStatus(otherCustomer.getId(), Role.CUSTOMER, created.getId(), BookingStatus.CANCELLED, null));

        // Valid state transitions: PENDING -> CONFIRMED -> IN_PROGRESS -> COMPLETED
        Booking confirmed = bookingService.transitionBookingStatus(
                providerUser.getId(), Role.PROVIDER, created.getId(), BookingStatus.CONFIRMED, "Assigned lead plumber");
        assertEquals(BookingStatus.CONFIRMED, confirmed.getStatus());

        Booking inProgress = bookingService.transitionBookingStatus(
                providerUser.getId(), Role.PROVIDER, created.getId(), BookingStatus.IN_PROGRESS, "Work started");
        assertEquals(BookingStatus.IN_PROGRESS, inProgress.getStatus());

        Booking completed = bookingService.transitionBookingStatus(
                providerUser.getId(), Role.PROVIDER, created.getId(), BookingStatus.COMPLETED, "All leaks fixed");
        assertEquals(BookingStatus.COMPLETED, completed.getStatus());

        // Customer submits review after completion
        var review = bookingService.submitReview(customer.getId(), completed.getId(), 5, "Excellent timely work!");
        assertEquals(5, review.getRating());

        ProviderProfile updatedProvider = catalogService.findProviderById(provider.getId());
        assertEquals(1, updatedProvider.getReviewCount());
        assertEquals(0, new BigDecimal("5.00").compareTo(updatedProvider.getAverageRating()));
    }

    private User registerCustomer(String email) {
        RegistrationRequest r = new RegistrationRequest();
        r.setFullName("Test Homeowner");
        r.setEmail(email);
        r.setPassword("Secret@123");
        r.setPhone("9876543210");
        r.setCity("Bengaluru");
        r.setAddress("12 MG Road");
        r.setRole(Role.CUSTOMER);
        return userService.register(r);
    }

    private User registerProvider(String email, boolean construction) {
        RegistrationRequest r = new RegistrationRequest();
        r.setFullName("Test Provider");
        r.setEmail(email);
        r.setPassword("Secret@123");
        r.setPhone("9876500000");
        r.setCity("Bengaluru");
        r.setBusinessName("Test Build Co");
        r.setSpecialization("Plumbing");
        r.setExperienceYears(6);
        r.setBasePrice(new BigDecimal("500.00"));
        r.setOffersConstruction(construction);
        r.setRole(Role.PROVIDER);
        return userService.register(r);
    }
}
