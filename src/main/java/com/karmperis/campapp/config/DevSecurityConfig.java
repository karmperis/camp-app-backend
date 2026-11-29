package com.karmperis.campapp.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security configuration for the development profile.
 * <p>
 * Provides a permissive security filter chain intended for local development
 * and testing environments. All incoming requests are allowed without
 * authentication, and CSRF protection is disabled to simplify interaction with
 * development tools and clients.
 * <p>
 * This configuration is active only when the {@code dev} profile is enabled
 * and should not be used in production environments.
 */
@Configuration
@Profile("dev")
public class DevSecurityConfig {
    @Bean
    public SecurityFilterChain devSecurityFilterChain(HttpSecurity http)
            throws Exception {

        return http
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .csrf(csrf -> csrf.disable())
                .build();
    }
}