package com.homexa.repository;

import com.homexa.entity.ProjectExpense;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectExpenseRepository extends JpaRepository<ProjectExpense, Long> {

    List<ProjectExpense> findByProjectIdOrderByExpenseDateDescCreatedAtDesc(Long projectId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM ProjectExpense e WHERE e.project.id = :projectId")
    BigDecimal sumByProjectId(@Param("projectId") Long projectId);
}
