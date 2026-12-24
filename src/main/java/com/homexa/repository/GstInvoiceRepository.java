package com.homexa.repository;

import com.homexa.entity.GstInvoice;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for Indian GST electronic invoices.
 */
public interface GstInvoiceRepository extends JpaRepository<GstInvoice, Long> {

    @Query("""
            SELECT i FROM GstInvoice i
            JOIN FETCH i.customer c
            JOIN FETCH c.user
            JOIN FETCH i.provider p
            JOIN FETCH p.user
            LEFT JOIN FETCH i.booking
            WHERE i.booking.id = :bookingId
            """)
    Optional<GstInvoice> findByBookingId(@Param("bookingId") Long bookingId);

    boolean existsByBookingId(Long bookingId);

    @Query("""
            SELECT i FROM GstInvoice i
            JOIN FETCH i.customer c
            JOIN FETCH c.user cu
            JOIN FETCH i.provider p
            JOIN FETCH p.user pu
            LEFT JOIN FETCH i.booking
            WHERE cu.id = :userId
            ORDER BY i.invoiceDate DESC
            """)
    List<GstInvoice> findByCustomerUserIdOrderByInvoiceDateDesc(@Param("userId") Long userId);

    @Query("""
            SELECT i FROM GstInvoice i
            JOIN FETCH i.customer c
            JOIN FETCH c.user cu
            JOIN FETCH i.provider p
            JOIN FETCH p.user pu
            LEFT JOIN FETCH i.booking
            WHERE pu.id = :userId
            ORDER BY i.invoiceDate DESC
            """)
    List<GstInvoice> findByProviderUserIdOrderByInvoiceDateDesc(@Param("userId") Long userId);

    @Query("""
            SELECT i FROM GstInvoice i
            JOIN FETCH i.customer c
            JOIN FETCH c.user
            JOIN FETCH i.provider p
            JOIN FETCH p.user
            LEFT JOIN FETCH i.booking
            ORDER BY i.invoiceDate DESC
            """)
    List<GstInvoice> findAllWithDetailsOrderByInvoiceDateDesc();
}
