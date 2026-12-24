package com.homexa.service;

import com.homexa.entity.ProviderProfile;
import com.homexa.entity.Review;
import com.homexa.entity.ServiceCategory;
import com.homexa.exception.DuplicateResourceException;
import com.homexa.exception.ResourceNotFoundException;
import com.homexa.exception.UnauthorizedActionException;
import com.homexa.repository.ProviderProfileRepository;
import com.homexa.repository.ReviewRepository;
import com.homexa.repository.ServiceCategoryRepository;
import com.homexa.repository.ServiceRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages service categories, provider catalog discovery, and provider service offerings.
 */
@Service
public class CatalogService {

    private final ServiceCategoryRepository categoryRepository;
    private final ServiceRepository serviceRepository;
    private final ProviderProfileRepository providerRepository;
    private final ReviewRepository reviewRepository;

    public CatalogService(
            ServiceCategoryRepository categoryRepository,
            ServiceRepository serviceRepository,
            ProviderProfileRepository providerRepository,
            ReviewRepository reviewRepository) {
        this.categoryRepository = categoryRepository;
        this.serviceRepository = serviceRepository;
        this.providerRepository = providerRepository;
        this.reviewRepository = reviewRepository;
    }

    @Transactional(readOnly = true)
    public List<ServiceCategory> findActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<ServiceCategory> findAllCategories() {
        return categoryRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public ServiceCategory createCategory(String name, String description, String iconName, boolean constructionCategory) {
        if (categoryRepository.findByNameIgnoreCase(name.trim()).isPresent()) {
            throw new DuplicateResourceException("A service category with this name already exists.");
        }
        String slug = name.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
        ServiceCategory category = new ServiceCategory(name.trim(), slug, description.trim(), iconName, constructionCategory);
        return categoryRepository.save(category);
    }

    @Transactional
    public ServiceCategory toggleCategoryActive(Long categoryId) {
        ServiceCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Service category not found."));
        category.setActive(!category.isActive());
        return categoryRepository.save(category);
    }

    @Transactional(readOnly = true)
    public List<ProviderProfile> findApprovedProviders() {
        return providerRepository.findAllApprovedActive();
    }

    @Transactional(readOnly = true)
    public ProviderProfile findProviderById(Long providerId) {
        return providerRepository.findByIdWithUser(providerId)
                .orElseThrow(() -> new ResourceNotFoundException("Service provider not found."));
    }

    @Transactional(readOnly = true)
    public List<com.homexa.entity.Service> searchServices(
            String keyword,
            Long categoryId,
            String location,
            BigDecimal maxPrice,
            Double minRating) {
        String normalizedKeyword = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        String normalizedLocation = location == null ? "" : location.trim().toLowerCase(Locale.ROOT);

        return serviceRepository.findAllActiveMarketplaceServices().stream()
                .filter(s -> categoryId == null || s.getCategory().getId().equals(categoryId))
                .filter(s -> normalizedLocation.isEmpty() || "all".equals(normalizedLocation)
                        || s.getProvider().getLocation().toLowerCase(Locale.ROOT).contains(normalizedLocation))
                .filter(s -> maxPrice == null || s.getPrice().compareTo(maxPrice) <= 0)
                .filter(s -> minRating == null || s.getProvider().getAverageRating().doubleValue() >= minRating)
                .filter(s -> normalizedKeyword.isEmpty()
                        || s.getTitle().toLowerCase(Locale.ROOT).contains(normalizedKeyword)
                        || s.getDescription().toLowerCase(Locale.ROOT).contains(normalizedKeyword)
                        || s.getCategory().getName().toLowerCase(Locale.ROOT).contains(normalizedKeyword)
                        || s.getProvider().getBusinessName().toLowerCase(Locale.ROOT).contains(normalizedKeyword)
                        || s.getProvider().getSpecialization().toLowerCase(Locale.ROOT).contains(normalizedKeyword))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> getDistinctApprovedLocations() {
        return providerRepository.findAllApprovedActive().stream()
                .map(ProviderProfile::getLocation)
                .distinct()
                .sorted()
                .toList();
    }

    @Transactional(readOnly = true)
    public List<com.homexa.entity.Service> findServicesByProviderId(Long providerId) {
        return serviceRepository.findByProviderId(providerId);
    }

    @Transactional(readOnly = true)
    public com.homexa.entity.Service findServiceById(Long serviceId) {
        return serviceRepository.findByIdWithDetails(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Service not found."));
    }

    @Transactional
    public com.homexa.entity.Service saveProviderService(
            Long providerUserId,
            Long existingServiceId,
            Long categoryId,
            String title,
            String description,
            BigDecimal price,
            String priceUnit,
            int estimatedDurationHours) {
        ProviderProfile provider = providerRepository.findByUserId(providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Provider profile not found."));
        ServiceCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));

        com.homexa.entity.Service service;
        if (existingServiceId != null) {
            service = serviceRepository.findByIdWithDetails(existingServiceId)
                    .orElseThrow(() -> new ResourceNotFoundException("Service not found."));
            if (!service.getProvider().getId().equals(provider.getId())) {
                throw new UnauthorizedActionException("You can only modify your own services.");
            }
        } else {
            service = new com.homexa.entity.Service();
            service.setProvider(provider);
        }

        service.setCategory(category);
        service.setTitle(title.trim());
        service.setDescription(description.trim());
        service.setPrice(price);
        service.setPriceUnit(priceUnit.trim());
        service.setEstimatedDurationHours(estimatedDurationHours);
        service.setActive(true);
        return serviceRepository.save(service);
    }

    @Transactional
    public void toggleServiceActive(Long providerUserId, Long serviceId) {
        com.homexa.entity.Service service = findServiceById(serviceId);
        if (!service.getProvider().getUser().getId().equals(providerUserId)) {
            throw new UnauthorizedActionException("You can only update your own services.");
        }
        service.setActive(!service.isActive());
        serviceRepository.save(service);
    }

    @Transactional(readOnly = true)
    public List<Review> findReviewsForProvider(Long providerId) {
        return reviewRepository.findByProviderIdWithDetails(providerId);
    }
}
