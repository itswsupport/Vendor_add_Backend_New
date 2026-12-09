package com.repl.vendor.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * POST /reporting-levels, PUT /reporting-levels/{id} — who approves at which level.
 * categoryName is required for the per-category levels (1, 2, 3) and ignored for level 4.
 */
public record ReportingLevelRequest(
		@NotNull(message = "Select the approver.") Long authorityEmpCode,
		@NotNull(message = "Select the level.") @Min(1) @Max(4) Integer level,
		@Size(max = 255) String categoryName,
		@Size(max = 500) String description,
		@Min(0) @Max(1) Integer status) {
}
