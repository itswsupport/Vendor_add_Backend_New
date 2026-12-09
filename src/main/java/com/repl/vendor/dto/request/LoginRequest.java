package com.repl.vendor.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** POST /auth/login */
public record LoginRequest(
		@NotNull(message = "Employee code is required.") @Positive(message = "Employee code must be a number.") Long empCode,
		String password) {
}
