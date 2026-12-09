package com.repl.vendor.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** POST /categories, PUT /categories/{id}. status is optional (default Active on create). */
public record CategoryRequest(
		@NotBlank(message = "Category name is required.") @Size(max = 255) String name,
		@Size(max = 255) String description,
		@Min(0) @Max(1) Integer status) {
}
