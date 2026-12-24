package com.homexa.repository;

import com.homexa.entity.ServiceCategory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceCategoryRepository extends JpaRepository<ServiceCategory, Long> {

    Optional<ServiceCategory> findBySlug(String slug);

    Optional<ServiceCategory> findByNameIgnoreCase(String name);

    List<ServiceCategory> findByActiveTrueOrderByNameAsc();

    List<ServiceCategory> findAllByOrderByNameAsc();
}
