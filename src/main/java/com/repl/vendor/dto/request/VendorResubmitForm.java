package com.repl.vendor.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * POST /vendor-requests/{id}/resubmit (multipart/form-data) — a rejected request corrected
 * and sent back. The category cannot change; only attachments that are sent are replaced.
 */
public record VendorResubmitForm(
		@NotBlank(message = "Please enter Supplier Name.") @Size(max = 255) String vendorName,
		@NotBlank(message = "Please enter Supplier Email.") @Email(message = "Please enter a valid email address.") @Size(max = 50) String vendorEmail,
		@NotNull(message = "Please select Sub Category.") Integer subCategoryId,
		@NotBlank(message = "Please select GST Applicable.") @Pattern(regexp = "YES|NO", message = "GST Applicable must be YES or NO.") String gstApplicable,
		@Pattern(regexp = "VENDOR|CUSTOMER CODE|BOTH", message = "Unknown supplier type.") String supplierType,
		@Size(max = 50) String gstR1,
		@Size(max = 50) String gst3B,
		@NotBlank(message = "Please enter Remark.")
		@Size(max = 500, message = "Remark can be at most 500 characters.") String remark,
		/** Why the employee is re-submitting; saved as the comment of the -1 history row. */
		@NotBlank(message = "Please enter Re-submit Reason.")
		@Size(max = 500, message = "Re-submit Reason can be up to 500 characters.") String resubmitComment) {
}
