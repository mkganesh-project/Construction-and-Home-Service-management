package com.homexa.repository;

import com.homexa.entity.Quotation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuotationRepository extends JpaRepository<Quotation, Long> {

    @Query("""
            SELECT q FROM Quotation q
            JOIN FETCH q.quotationRequest qr
            JOIN FETCH qr.customer c
            JOIN FETCH c.user
            JOIN FETCH q.provider p
            JOIN FETCH p.user
            WHERE q.id = :id
            """)
    Optional<Quotation> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT q FROM Quotation q
            JOIN FETCH q.quotationRequest qr
            JOIN FETCH qr.customer c
            JOIN FETCH c.user
            JOIN FETCH q.provider p
            WHERE p.id = :providerId
            ORDER BY q.createdAt DESC
            """)
    List<Quotation> findByProviderIdWithDetails(@Param("providerId") Long providerId);

    boolean existsByQuotationRequestIdAndProviderId(Long quotationRequestId, Long providerId);

    List<Quotation> findByQuotationRequestId(Long quotationRequestId);
}
