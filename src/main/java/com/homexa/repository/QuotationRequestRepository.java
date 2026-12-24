package com.homexa.repository;

import com.homexa.entity.QuotationRequest;
import com.homexa.enums.QuotationRequestStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuotationRequestRepository extends JpaRepository<QuotationRequest, Long> {

    @Query("""
            SELECT DISTINCT qr FROM QuotationRequest qr
            JOIN FETCH qr.customer c
            JOIN FETCH c.user
            LEFT JOIN FETCH qr.quotations q
            LEFT JOIN FETCH q.provider p
            WHERE c.id = :customerId
            ORDER BY qr.createdAt DESC
            """)
    List<QuotationRequest> findByCustomerIdWithQuotations(@Param("customerId") Long customerId);

    @Query("""
            SELECT DISTINCT qr FROM QuotationRequest qr
            JOIN FETCH qr.customer c
            JOIN FETCH c.user
            LEFT JOIN FETCH qr.quotations q
            LEFT JOIN FETCH q.provider p
            WHERE qr.status IN :statuses
            ORDER BY qr.createdAt DESC
            """)
    List<QuotationRequest> findByStatusInWithDetails(@Param("statuses") Collection<QuotationRequestStatus> statuses);

    @Query("""
            SELECT DISTINCT qr FROM QuotationRequest qr
            JOIN FETCH qr.customer c
            JOIN FETCH c.user
            LEFT JOIN FETCH qr.quotations q
            LEFT JOIN FETCH q.provider p
            WHERE qr.id = :id
            """)
    Optional<QuotationRequest> findByIdWithDetails(@Param("id") Long id);
}
