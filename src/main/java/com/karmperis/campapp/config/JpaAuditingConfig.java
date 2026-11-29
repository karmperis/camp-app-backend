package com.karmperis.campapp.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Enables JPA auditing for persistence operations.
 */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
