package com.homexa.repository;

import com.homexa.entity.CustomerProfile;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, Long> {

    @Query("SELECT c FROM CustomerProfile c JOIN FETCH c.user WHERE c.user.id = :userId")
    Optional<CustomerProfile> findByUserId(@Param("userId") Long userId);

    @Query("SELECT c FROM CustomerProfile c JOIN FETCH c.user WHERE LOWER(c.user.email) = LOWER(:email)")
    Optional<CustomerProfile> findByUserEmail(@Param("email") String email);
}
