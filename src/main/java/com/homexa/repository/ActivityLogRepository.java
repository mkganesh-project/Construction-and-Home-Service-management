package com.homexa.repository;

import com.homexa.entity.ActivityLog;
import com.homexa.enums.Role;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for platform-wide activity audit logs.
 */
public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {

    List<ActivityLog> findTop150ByOrderByCreatedAtDesc();

    List<ActivityLog> findByActorRoleOrderByCreatedAtDesc(Role actorRole);
}
