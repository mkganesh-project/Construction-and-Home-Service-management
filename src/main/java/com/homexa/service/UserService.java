package com.homexa.service;

import com.homexa.dto.RegistrationRequest;
import com.homexa.entity.CustomerProfile;
import com.homexa.entity.ProviderProfile;
import com.homexa.entity.User;
import com.homexa.enums.AvailabilityStatus;
import com.homexa.enums.NotificationType;
import com.homexa.enums.Role;
import com.homexa.exception.DuplicateResourceException;
import com.homexa.exception.ResourceNotFoundException;
import com.homexa.exception.UnauthorizedActionException;
import com.homexa.repository.CustomerProfileRepository;
import com.homexa.repository.ProviderProfileRepository;
import com.homexa.repository.UserRepository;
import java.math.BigDecimal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles user registration, profile retrieval, and profile updates for customers and providers.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final CustomerProfileRepository customerProfileRepository;
    private final ProviderProfileRepository providerProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public UserService(
            UserRepository userRepository,
            CustomerProfileRepository customerProfileRepository,
            ProviderProfileRepository providerProfileRepository,
            PasswordEncoder passwordEncoder,
            NotificationService notificationService,
            ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.customerProfileRepository = customerProfileRepository;
        this.providerProfileRepository = providerProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    @Transactional
    public User register(RegistrationRequest request) {
        if (request.getRole() == Role.ADMIN) {
            throw new UnauthorizedActionException("Public registration cannot create Administrator accounts.");
        }
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email address already exists.");
        }

        User user = new User(
                request.getFullName().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.getPassword()),
                request.getPhone().trim(),
                request.getCity().trim(),
                request.getRole());
        user.setActive(true);
        User savedUser = userRepository.save(user);

        if (request.getRole() == Role.CUSTOMER) {
            CustomerProfile profile = new CustomerProfile(
                    savedUser,
                    request.getAddress() != null && !request.getAddress().isBlank() ? request.getAddress().trim() : request.getCity().trim(),
                    request.getCity().trim(),
                    request.getPincode() != null ? request.getPincode().trim() : "");
            customerProfileRepository.save(profile);
            notificationService.notifyUser(
                    savedUser,
                    "Welcome to Homexa",
                    "Your homeowner account is active. Explore verified professionals or request construction quotes.",
                    NotificationType.SYSTEM,
                    "customer/dashboard");
        } else {
            ProviderProfile provider = new ProviderProfile();
            provider.setUser(savedUser);
            provider.setBusinessName(request.getBusinessName() != null && !request.getBusinessName().isBlank()
                    ? request.getBusinessName().trim()
                    : savedUser.getFullName() + " Services");
            provider.setSpecialization(request.getSpecialization() != null && !request.getSpecialization().isBlank()
                    ? request.getSpecialization().trim()
                    : "General Home Services");
            provider.setExperienceYears(Math.max(0, request.getExperienceYears()));
            provider.setLocation(request.getCity().trim());
            provider.setBasePrice(request.getBasePrice() != null ? request.getBasePrice() : new BigDecimal("500.00"));
            provider.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
            provider.setApproved(false);
            provider.setOffersConstruction(request.isOffersConstruction());
            provider.setBio(request.getBio() != null ? request.getBio().trim() : "Verified Homexa professional.");
            providerProfileRepository.save(provider);

            notificationService.notifyUser(
                    savedUser,
                    "Provider Account Created",
                    "Your service provider profile is pending administrator approval before appearing in public listings.",
                    NotificationType.SYSTEM,
                    "provider/dashboard");
        }
        activityLogService.record(
                savedUser,
                "USER_REGISTERED",
                savedUser.getEmail(),
                "New " + savedUser.getRole().getDisplayName() + " registered from " + savedUser.getCity());
        return savedUser;
    }

    @Transactional(readOnly = true)
    public CustomerProfile getCustomerProfileByUserId(Long userId) {
        return customerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found."));
    }

    @Transactional(readOnly = true)
    public ProviderProfile getProviderProfileByUserId(Long userId) {
        return providerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Provider profile not found."));
    }

    @Transactional
    public CustomerProfile updateCustomerProfile(
            Long userId,
            String fullName,
            String phone,
            String city,
            String address,
            String pincode,
            String preferredContactTime) {
        CustomerProfile profile = getCustomerProfileByUserId(userId);
        User user = profile.getUser();
        user.setFullName(fullName.trim());
        user.setPhone(phone.trim());
        user.setCity(city.trim());
        profile.setCity(city.trim());
        profile.setAddress(address != null ? address.trim() : "");
        profile.setPincode(pincode != null ? pincode.trim() : "");
        profile.setPreferredContactTime(preferredContactTime != null ? preferredContactTime.trim() : "");
        userRepository.save(user);
        return customerProfileRepository.save(profile);
    }

    @Transactional
    public ProviderProfile updateProviderProfile(
            Long userId,
            String fullName,
            String phone,
            String businessName,
            String specialization,
            int experienceYears,
            String location,
            BigDecimal basePrice,
            AvailabilityStatus availabilityStatus,
            boolean offersConstruction,
            String bio) {
        ProviderProfile provider = getProviderProfileByUserId(userId);
        User user = provider.getUser();
        user.setFullName(fullName.trim());
        user.setPhone(phone.trim());
        user.setCity(location.trim());
        provider.setBusinessName(businessName.trim());
        provider.setSpecialization(specialization.trim());
        provider.setExperienceYears(experienceYears);
        provider.setLocation(location.trim());
        provider.setBasePrice(basePrice);
        provider.setAvailabilityStatus(availabilityStatus);
        provider.setOffersConstruction(offersConstruction);
        provider.setBio(bio != null ? bio.trim() : "");
        userRepository.save(user);
        return providerProfileRepository.save(provider);
    }

    @Transactional
    public ProviderProfile updateProviderAvailability(Long userId, AvailabilityStatus availabilityStatus) {
        ProviderProfile provider = getProviderProfileByUserId(userId);
        provider.setAvailabilityStatus(availabilityStatus);
        return providerProfileRepository.save(provider);
    }
}
