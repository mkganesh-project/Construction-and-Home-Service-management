package com.homexa.repository;

import com.homexa.entity.ProjectMilestone;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectMilestoneRepository extends JpaRepository<ProjectMilestone, Long> {

    List<ProjectMilestone> findByProjectIdOrderBySequenceOrderAsc(Long projectId);

    @Query("""
            SELECT pm FROM ProjectMilestone pm
            JOIN FETCH pm.project p
            JOIN FETCH p.customer c
            JOIN FETCH c.user
            JOIN FETCH p.contractor con
            JOIN FETCH con.user
            WHERE pm.id = :id
            """)
    Optional<ProjectMilestone> findByIdWithProjectDetails(@Param("id") Long id);
}
