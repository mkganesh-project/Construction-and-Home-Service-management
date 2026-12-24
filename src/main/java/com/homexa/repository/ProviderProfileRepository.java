package com.homexa.repository;

import com.homexa.entity.ProviderProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProviderProfileRepository extends JpaRepository<ProviderProfile, Long> {

    @Query("SELECT p FROM ProviderProfile p JOIN FETCH p.user WHERE p.id = :id")
    Optional<ProviderProfile> findByIdWithUser(@Param("id") Long id);

    @Query("SELECT p FROM ProviderProfile p JOIN FETCH p.user WHERE p.user.id = :userId")
    Optional<ProviderProfile> findByUserId(@Param("userId") Long userId);

    @Query("SELECT p FROM ProviderProfile p JOIN FETCH p.user WHERE LOWER(p.user.email) = LOWER(:email)")
    Optional<ProviderProfile> findByUserEmail(@Param("email") String email);

    @Query("SELECT p FROM ProviderProfile p JOIN FETCH p.user WHERE p.approved = true AND p.user.active = true ORDER BY p.averageRating DESC, p.experienceYears DESC")
    List<ProviderProfile> findAllApprovedActive();

    @Query("SELECT p FROM ProviderProfile p JOIN FETCH p.user ORDER BY p.approved ASC, p.createdAt DESC")
    List<ProviderProfile> findAllWithUser();

    long countByApprovedTrue();

    long countByApprovedFalse();
}
