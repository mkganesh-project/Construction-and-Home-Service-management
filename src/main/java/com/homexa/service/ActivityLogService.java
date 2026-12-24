package com.homexa.service;

import com.homexa.entity.ActivityLog;
import com.homexa.entity.User;
import com.homexa.enums.Role;
import com.homexa.repository.ActivityLogRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records and queries real-time customer, service provider, and admin activities for full platform visibility.
 */
@Service
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    public ActivityLogService(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    @Transactional
    public void record(User actor, String actionType, String targetReference, String summary) {
        if (actor == null) {
            return;
        }
        record(actor.getFullName(), actor.getEmail(), actor.getRole(), actionType, targetReference, summary);
    }

    @Transactional
    public void record(
            String actorName,
            String actorEmail,
            Role actorRole,
            String actionType,
            String targetReference,
            String summary) {
        activityLogRepository.save(new ActivityLog(
                actorName,
                actorEmail,
                actorRole,
                actionType,
                targetReference,
                summary));
    }

    @Transactional(readOnly = true)
    public List<ActivityLog> findRecentActivity() {
        return activityLogRepository.findTop150ByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<ActivityLog> findByRole(Role role) {
        return activityLogRepository.findByActorRoleOrderByCreatedAtDesc(role);
    }
}
