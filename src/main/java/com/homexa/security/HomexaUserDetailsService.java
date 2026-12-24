package com.homexa.security;

import com.homexa.entity.User;
import com.homexa.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads Homexa users by email address for Spring Security authentication.
 */
@Service
public class HomexaUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public HomexaUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("No Homexa account found for email: " + email));
        return new HomexaUserDetails(user);
    }
}
