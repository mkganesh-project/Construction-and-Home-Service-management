package com.homexa.repository;

import com.homexa.entity.ConstructionProject;
import com.homexa.enums.ProjectStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConstructionProjectRepository extends JpaRepository<ConstructionProject, Long> {

    @Query("""
            SELECT DISTINCT cp FROM ConstructionProject cp
            JOIN FETCH cp.customer c
            JOIN FETCH c.user
            JOIN FETCH cp.contractor con
            JOIN FETCH con.user
            LEFT JOIN FETCH cp.milestones
            WHERE cp.id = :id
            """)
    Optional<ConstructionProject> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT cp FROM ConstructionProject cp
            JOIN FETCH cp.customer c
            JOIN FETCH c.user
            JOIN FETCH cp.contractor con
            JOIN FETCH con.user
            LEFT JOIN FETCH cp.milestones
            WHERE c.id = :customerId
            ORDER BY cp.createdAt DESC
            """)
    List<ConstructionProject> findByCustomerIdWithDetails(@Param("customerId") Long customerId);

    @Query("""
            SELECT DISTINCT cp FROM ConstructionProject cp
            JOIN FETCH cp.customer c
            JOIN FETCH c.user
            JOIN FETCH cp.contractor con
            JOIN FETCH con.user
            LEFT JOIN FETCH cp.milestones
            WHERE con.id = :contractorId
            ORDER BY cp.createdAt DESC
            """)
    List<ConstructionProject> findByContractorIdWithDetails(@Param("contractorId") Long contractorId);

    @Query("""
            SELECT DISTINCT cp FROM ConstructionProject cp
            JOIN FETCH cp.customer c
            JOIN FETCH c.user
            JOIN FETCH cp.contractor con
            JOIN FETCH con.user
            LEFT JOIN FETCH cp.milestones
            ORDER BY cp.createdAt DESC
            """)
    List<ConstructionProject> findAllWithDetails();

    long countByStatusIn(List<ProjectStatus> statuses);
}
