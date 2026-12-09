package com.repl.vendor.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** POST /sub-categories, PUT /sub-categories/{id}. */
public record SubCategoryRequest(
		@NotNull(message = "Select a category.") Long categoryId,
		@NotBlank(message = "Sub category name is required.") @Size(max = 255) String name,
		@Min(0) @Max(1) Integer status) {
}
