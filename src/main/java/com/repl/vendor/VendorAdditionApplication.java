package com.repl.vendor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
// @EnableAsync: mail is built and handled on a background thread (MailServiceImpl).
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Vendor Addition System (VAS) backend.
 *
 * Java 21 / Spring Boot 4 rewrite of the old VendorAddition backend, on the same db_ems
 * database. Packages are by feature: auth, employee, master/*, request, approval, report,
 * mail, with shared pieces in common.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableAsync
public class VendorAdditionApplication {

	public static void main(String[] args) {
		SpringApplication.run(VendorAdditionApplication.class, args);
	}
}
