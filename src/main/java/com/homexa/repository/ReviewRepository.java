package com.homexa.repository;

import com.homexa.entity.Review;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @Query("""
            SELECT r FROM Review r
            JOIN FETCH r.customer c
            JOIN FETCH c.user
            JOIN FETCH r.booking b
            JOIN FETCH b.service
            WHERE r.provider.id = :providerId
            ORDER BY r.createdAt DESC
            """)
    List<Review> findByProviderIdWithDetails(@Param("providerId") Long providerId);

    @Query("""
            SELECT r FROM Review r
            JOIN FETCH r.provider p
            JOIN FETCH r.booking b
            JOIN FETCH b.service
            WHERE r.customer.id = :customerId
            ORDER BY r.createdAt DESC
            """)
    List<Review> findByCustomerIdWithDetails(@Param("customerId") Long customerId);

    boolean existsByBookingId(Long bookingId);
}
