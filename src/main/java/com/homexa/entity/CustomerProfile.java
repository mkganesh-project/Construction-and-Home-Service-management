package com.homexa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

/**
 * Homeowner / customer profile linked one-to-one with a User account.
 */
@Entity
@Table(name = "customer_profiles")
public class CustomerProfile extends ProfileEntity {

    @Size(max = 250)
    @Column(name = "address", length = 250)
    private String address;

    @Size(max = 80)
    @Column(name = "city", length = 80)
    private String city;

    @Size(max = 10)
    @Column(name = "pincode", length = 10)
    private String pincode;

    @Size(max = 60)
    @Column(name = "preferred_contact_time", length = 60)
    private String preferredContactTime = "09:00 AM - 06:00 PM";

    @OneToMany(mappedBy = "customer", fetch = FetchType.LAZY)
    private List<Booking> bookings = new ArrayList<>();

    @OneToMany(mappedBy = "customer", fetch = FetchType.LAZY)
    private List<QuotationRequest> quotationRequests = new ArrayList<>();

    @OneToMany(mappedBy = "customer", fetch = FetchType.LAZY)
    private List<ConstructionProject> constructionProjects = new ArrayList<>();

    public CustomerProfile() {
    }

    public CustomerProfile(User user, String address, String city, String pincode) {
        setUser(user);
        this.address = address;
        this.city = city;
        this.pincode = pincode;
    }

    @Override
    public String getProfileSummary() {
        String name = getUser() != null ? getUser().getFullName() : "Customer";
        return name + " (" + (city != null ? city : "India") + ")";
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getPincode() {
        return pincode;
    }

    public void setPincode(String pincode) {
        this.pincode = pincode;
    }

    public String getPreferredContactTime() {
        return preferredContactTime;
    }

    public void setPreferredContactTime(String preferredContactTime) {
        this.preferredContactTime = preferredContactTime;
    }

    public List<Booking> getBookings() {
        return bookings;
    }

    public List<QuotationRequest> getQuotationRequests() {
        return quotationRequests;
    }

    public List<ConstructionProject> getConstructionProjects() {
        return constructionProjects;
    }
}
