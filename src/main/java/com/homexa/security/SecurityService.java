package com.homexa.security;

import com.homexa.entity.User;
import com.homexa.enums.Role;
import com.homexa.exception.UnauthorizedActionException;
import com.homexa.repository.UserRepository;
import com.vaadin.flow.spring.security.AuthenticationContext;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Central helper for resolving the currently logged-in user and role checks.
 */
@Service
public class SecurityService {

    private final AuthenticationContext authenticationContext;
    private final UserRepository userRepository;

    public SecurityService(AuthenticationContext authenticationContext, UserRepository userRepository) {
        this.authenticationContext = authenticationContext;
        this.userRepository = userRepository;
    }

    public Optional<HomexaUserDetails> getAuthenticatedPrincipal() {
        return authenticationContext.getAuthenticatedUser(HomexaUserDetails.class);
    }

    @Transactional(readOnly = true)
    public Optional<User> getCurrentUser() {
        return getAuthenticatedPrincipal()
                .flatMap(principal -> userRepository.findById(principal.getUserId()));
    }

    @Transactional(readOnly = true)
    public User requireCurrentUser() {
        return getCurrentUser()
                .orElseThrow(() -> new UnauthorizedActionException("Authentication is required to perform this action."));
    }

    public boolean isLoggedIn() {
        return getAuthenticatedPrincipal().isPresent();
    }

    public boolean hasRole(Role role) {
        return getAuthenticatedPrincipal()
                .map(principal -> principal.getRole() == role)
                .orElse(false);
    }

    public void logout() {
        authenticationContext.logout();
    }
}
