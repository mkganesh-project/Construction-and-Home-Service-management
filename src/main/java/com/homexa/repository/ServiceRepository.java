package com.homexa.repository;

import com.homexa.entity.Service;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ServiceRepository extends JpaRepository<Service, Long> {

    @Query("""
            SELECT s FROM Service s
            JOIN FETCH s.provider p
            JOIN FETCH p.user pu
            JOIN FETCH s.category c
            WHERE s.active = true AND p.approved = true AND pu.active = true AND c.active = true
            ORDER BY p.averageRating DESC, s.price ASC
            """)
    List<Service> findAllActiveMarketplaceServices();

    @Query("""
            SELECT s FROM Service s
            JOIN FETCH s.provider p
            JOIN FETCH p.user
            JOIN FETCH s.category
            WHERE p.id = :providerId
            ORDER BY s.createdAt DESC
            """)
    List<Service> findByProviderId(@Param("providerId") Long providerId);

    @Query("""
            SELECT s FROM Service s
            JOIN FETCH s.provider p
            JOIN FETCH p.user
            JOIN FETCH s.category c
            WHERE s.id = :id
            """)
    Optional<Service> findByIdWithDetails(@Param("id") Long id);
}
