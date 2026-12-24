package com.homexa.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.homexa.dto.AdminDashboardStats;
import com.homexa.dto.RegistrationRequest;
import com.homexa.entity.ProviderProfile;
import com.homexa.entity.User;
import com.homexa.enums.Role;
import com.homexa.exception.DuplicateResourceException;
import com.homexa.exception.UnauthorizedActionException;
import com.homexa.service.AdminService;
import com.homexa.service.UserService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * Verifies role restrictions during public registration, BCrypt password hashing,
 * provider approval flow, and live JDBC + JPA admin statistics.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SecurityAndRegistrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private AdminService adminService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void publicRegistrationRejectsAdminAndHashesPasswords() {
        RegistrationRequest adminAttempt = new RegistrationRequest();
        adminAttempt.setFullName("Rogue Admin");
        adminAttempt.setEmail("rogue@homexa.in");
        adminAttempt.setPassword("Secret@123");
        adminAttempt.setPhone("9876543210");
        adminAttempt.setCity("Bengaluru");
        adminAttempt.setRole(Role.ADMIN);

        assertThrows(UnauthorizedActionException.class, () -> userService.register(adminAttempt));

        RegistrationRequest providerReq = new RegistrationRequest();
        providerReq.setFullName("Suresh Contractor");
        providerReq.setEmail("suresh@homexa.in");
        providerReq.setPassword("StrongPass@123");
        providerReq.setPhone("9876543211");
        providerReq.setCity("Chennai");
        providerReq.setBusinessName("Suresh Civil Works");
        providerReq.setSpecialization("Civil Construction");
        providerReq.setBasePrice(new BigDecimal("850.00"));
        providerReq.setRole(Role.PROVIDER);

        User saved = userService.register(providerReq);
        assertNotEquals("StrongPass@123", saved.getPasswordHash());
        assertTrue(passwordEncoder.matches("StrongPass@123", saved.getPasswordHash()));

        // Duplicate email must fail
        assertThrows(DuplicateResourceException.class, () -> userService.register(providerReq));

        // Newly registered provider starts unapproved until admin approves
        ProviderProfile profile = userService.getProviderProfileByUserId(saved.getId());
        assertFalse(profile.isApproved());

        adminService.setProviderApproval(profile.getId(), true);
        assertTrue(userService.getProviderProfileByUserId(saved.getId()).isApproved());

        AdminDashboardStats stats = adminService.getDashboardStats();
        assertEquals(1L, stats.totalProviders());
        assertEquals(1L, stats.approvedProviders());
    }
}
