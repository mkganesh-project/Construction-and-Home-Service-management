package com.homexa.entity;

import com.homexa.enums.AvailabilityStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Service provider and construction contractor profile linked one-to-one with a User.
 */
@Entity
@Table(name = "provider_profiles")
public class ProviderProfile extends ProfileEntity {

    @NotBlank(message = "Business or professional name is required")
    @Size(max = 120)
    @Column(name = "business_name", nullable = false, length = 120)
    private String businessName;

    @NotBlank(message = "Primary specialization is required")
    @Size(max = 120)
    @Column(name = "specialization", nullable = false, length = 120)
    private String specialization;

    @Min(0)
    @Max(60)
    @Column(name = "experience_years", nullable = false)
    private int experienceYears;

    @NotBlank(message = "Service location is required")
    @Size(max = 100)
    @Column(name = "location", nullable = false, length = 100)
    private String location;

    @NotNull
    @DecimalMin(value = "0.0", inclusive = false)
    @Column(name = "base_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal basePrice;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "availability_status", nullable = false, length = 20)
    private AvailabilityStatus availabilityStatus = AvailabilityStatus.AVAILABLE;

    @Column(name = "approved", nullable = false)
    private boolean approved = false;

    @Column(name = "offers_construction", nullable = false)
    private boolean offersConstruction = false;

    @Size(max = 1000)
    @Column(name = "bio", length = 1000)
    private String bio;

    @Column(name = "profile_image_url", length = 250)
    private String profileImageUrl;

    @Column(name = "average_rating", nullable = false, precision = 3, scale = 2)
    private BigDecimal averageRating = BigDecimal.ZERO;

    @Column(name = "review_count", nullable = false)
    private int reviewCount = 0;

    @OneToMany(mappedBy = "provider", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Service> services = new ArrayList<>();

    @OneToMany(mappedBy = "provider", fetch = FetchType.LAZY)
    private List<Booking> bookings = new ArrayList<>();

    @OneToMany(mappedBy = "provider", fetch = FetchType.LAZY)
    private List<Quotation> quotations = new ArrayList<>();

    @OneToMany(mappedBy = "contractor", fetch = FetchType.LAZY)
    private List<ConstructionProject> constructionProjects = new ArrayList<>();

    @OneToMany(mappedBy = "provider", fetch = FetchType.LAZY)
    private List<Review> reviews = new ArrayList<>();

    public ProviderProfile() {
    }

    @Override
    public String getProfileSummary() {
        return businessName + " - " + specialization + " (" + experienceYears + " yrs, " + location + ")";
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public int getExperienceYears() {
        return experienceYears;
    }

    public void setExperienceYears(int experienceYears) {
        this.experienceYears = experienceYears;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public AvailabilityStatus getAvailabilityStatus() {
        return availabilityStatus;
    }

    public void setAvailabilityStatus(AvailabilityStatus availabilityStatus) {
        this.availabilityStatus = availabilityStatus;
    }

    public boolean isApproved() {
        return approved;
    }

    public void setApproved(boolean approved) {
        this.approved = approved;
    }

    public boolean isOffersConstruction() {
        return offersConstruction;
    }

    public void setOffersConstruction(boolean offersConstruction) {
        this.offersConstruction = offersConstruction;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getProfileImageUrl() {
        return profileImageUrl;
    }

    public void setProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }

    public BigDecimal getAverageRating() {
        return averageRating;
    }

    public void setAverageRating(BigDecimal averageRating) {
        this.averageRating = averageRating;
    }

    public int getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(int reviewCount) {
        this.reviewCount = reviewCount;
    }

    public List<Service> getServices() {
        return services;
    }

    public List<Booking> getBookings() {
        return bookings;
    }

    public List<Quotation> getQuotations() {
        return quotations;
    }

    public List<ConstructionProject> getConstructionProjects() {
        return constructionProjects;
    }

    public List<Review> getReviews() {
        return reviews;
    }
}
