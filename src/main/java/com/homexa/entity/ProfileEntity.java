package com.homexa.entity;

import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.OneToOne;

/**
 * Abstract profile base class shared by CustomerProfile and ProviderProfile.
 * Demonstrates inheritance and polymorphic profile summarization.
 */
@MappedSuperclass
public abstract class ProfileEntity extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public abstract String getProfileSummary();
}
