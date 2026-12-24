package com.homexa.repository;

import com.homexa.entity.Booking;
import com.homexa.enums.BookingStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.customer c
            JOIN FETCH c.user
            JOIN FETCH b.provider p
            JOIN FETCH p.user
            JOIN FETCH b.service s
            JOIN FETCH s.category
            LEFT JOIN FETCH b.review
            WHERE b.id = :id
            """)
    Optional<Booking> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.customer c
            JOIN FETCH c.user
            JOIN FETCH b.provider p
            JOIN FETCH p.user
            JOIN FETCH b.service s
            JOIN FETCH s.category
            LEFT JOIN FETCH b.review
            WHERE c.id = :customerId
            ORDER BY b.scheduledDate DESC, b.createdAt DESC
            """)
    List<Booking> findByCustomerIdWithDetails(@Param("customerId") Long customerId);

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.customer c
            JOIN FETCH c.user
            JOIN FETCH b.provider p
            JOIN FETCH p.user
            JOIN FETCH b.service s
            JOIN FETCH s.category
            LEFT JOIN FETCH b.review
            WHERE p.id = :providerId
            ORDER BY b.scheduledDate DESC, b.createdAt DESC
            """)
    List<Booking> findByProviderIdWithDetails(@Param("providerId") Long providerId);

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.customer c
            JOIN FETCH c.user
            JOIN FETCH b.provider p
            JOIN FETCH p.user
            JOIN FETCH b.service s
            ORDER BY b.createdAt DESC
            """)
    List<Booking> findAllWithDetails();

    boolean existsByProviderIdAndScheduledDateAndScheduledTimeSlotAndStatusIn(
            Long providerId,
            LocalDate scheduledDate,
            String scheduledTimeSlot,
            Collection<BookingStatus> statuses);

    long countByStatus(BookingStatus status);

    @Query("SELECT COALESCE(SUM(b.quotedPrice), 0) FROM Booking b WHERE b.status = :status")
    BigDecimal sumQuotedPriceByStatus(@Param("status") BookingStatus status);

    @Query("SELECT COALESCE(SUM(b.quotedPrice), 0) FROM Booking b WHERE b.provider.id = :providerId AND b.status = :status")
    BigDecimal sumProviderEarningsByStatus(@Param("providerId") Long providerId, @Param("status") BookingStatus status);

    @Query("SELECT COALESCE(SUM(b.quotedPrice), 0) FROM Booking b WHERE b.status NOT IN ('REJECTED', 'CANCELLED')")
    BigDecimal sumActivePlatformBookingValue();
}
