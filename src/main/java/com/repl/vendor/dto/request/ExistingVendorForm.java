package com.repl.vendor.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * POST /vendor-requests/{id}/existing-update (multipart/form-data) — the requester asks the
 * budget controller to update an already-approved vendor (new email / documents).
 */
public record ExistingVendorForm(
		@NotBlank(message = "Please enter Supplier Email.") @Email(message = "Please enter a valid email address.") @Size(max = 50) String vendorEmail,
		@NotBlank(message = "Please enter a comment.") @Size(max = 255) String comment) {
}
