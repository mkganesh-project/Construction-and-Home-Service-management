package com.homexa.entity;

import java.time.LocalDateTime;

/**
 * Contract for auditable domain entities that track creation and modification timestamps.
 */
public interface Auditable {
    LocalDateTime getCreatedAt();

    LocalDateTime getUpdatedAt();
}
