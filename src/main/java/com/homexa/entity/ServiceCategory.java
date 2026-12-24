package com.homexa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a home service or construction discipline on Homexa.
 */
@Entity
@Table(name = "service_categories")
public class ServiceCategory extends BaseEntity {

    @NotBlank(message = "Category name is required")
    @Size(max = 80)
    @Column(name = "name", nullable = false, unique = true, length = 80)
    private String name;

    @NotBlank
    @Size(max = 90)
    @Column(name = "slug", nullable = false, unique = true, length = 90)
    private String slug;

    @NotBlank
    @Size(max = 400)
    @Column(name = "description", nullable = false, length = 400)
    private String description;

    @NotBlank
    @Column(name = "icon_name", nullable = false, length = 60)
    private String iconName;

    @Column(name = "construction_category", nullable = false)
    private boolean constructionCategory = false;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "category", fetch = FetchType.LAZY)
    private List<Service> services = new ArrayList<>();

    public ServiceCategory() {
    }

    public ServiceCategory(String name, String slug, String description, String iconName, boolean constructionCategory) {
        this.name = name;
        this.slug = slug;
        this.description = description;
        this.iconName = iconName;
        this.constructionCategory = constructionCategory;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getIconName() {
        return iconName;
    }

    public void setIconName(String iconName) {
        this.iconName = iconName;
    }

    public boolean isConstructionCategory() {
        return constructionCategory;
    }

    public void setConstructionCategory(boolean constructionCategory) {
        this.constructionCategory = constructionCategory;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public List<Service> getServices() {
        return services;
    }
}
