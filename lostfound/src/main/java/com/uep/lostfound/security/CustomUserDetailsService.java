package com.uep.lostfound.security;

import com.uep.lostfound.model.User;
import com.uep.lostfound.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        log.info("🔐 Loading user by email: {}", email);

        // 1. Try to find user
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.error("❌ User not found: {}", email);
                    return new UsernameNotFoundException("User not found: " + email);
                });

        log.info("✅ User found: {}", user.getEmail());
        log.info("📋 User details - Role: {}, Active: {}",
                user.getRole(), user.isActive());

        // 2. Check if user is active (using whichever field exists)
        if (!user.isActive() && !user.isEnabled()) {
            log.warn("⚠️ User account is inactive: {}", email);
            throw new UsernameNotFoundException("User account is inactive");
        }

        // 3. Check if user is blocked
        if (user.isBlocked()) {
            log.warn("🚫 User account is blocked: {}", email);
            throw new UsernameNotFoundException("User account is blocked");
        }

        // 4. Create authorities from role
        String authority = "ROLE_" + user.getRole().name();
        log.info("👑 Assigning authority: {}", authority);

        // 5. Build UserDetails
        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPassword(),
                user.isEnabled(),          // enabled
                user.isAccountNonExpired(), // accountNonExpired
                user.isCredentialsNonExpired(), // credentialsNonExpired
                user.isAccountNonLocked(), // accountNonLocked
                Collections.singletonList(new SimpleGrantedAuthority(authority))
        );
    }
}