package com.repl.vendor.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.repl.vendor.model.EmailConfiguration;

public interface EmailConfigurationRepository extends JpaRepository<EmailConfiguration, Long> {
}
