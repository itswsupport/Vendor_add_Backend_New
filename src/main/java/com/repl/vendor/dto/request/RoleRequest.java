package com.repl.vendor.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** POST /roles, PUT /roles/{id}. A new role is always Active; status applies on update. */
public record RoleRequest(
		@NotBlank(message = "Role name is required.") @Size(max = 100) String name,
		@Size(max = 255) String description,
		@Min(0) @Max(1) Integer status) {
}
