package com.repl.vendor.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * The text fields of POST /vendor-requests (multipart/form-data). The attachments travel in
 * the same request as file parts named by {@link com.repl.vendor.constant.DocumentType#key()}.
 */
public record VendorRequestForm(
		@NotBlank(message = "Please enter Supplier Name.") @Size(max = 255) String vendorName,
		@NotBlank(message = "Please enter Supplier Email.") @Email(message = "Please enter a valid email address.") @Size(max = 50) String vendorEmail,
		@NotNull(message = "Please select Category.") Integer categoryId,
		@NotNull(message = "Please select Sub Category.") Integer subCategoryId,
		@NotBlank(message = "Please select GST Applicable.") @Pattern(regexp = "YES|NO", message = "GST Applicable must be YES or NO.") String gstApplicable,
		@NotBlank(message = "Please select Supplier Type.") @Pattern(regexp = "VENDOR|CUSTOMER CODE|BOTH", message = "Unknown supplier type.") String supplierType,
		@Size(max = 50) String gstR1,
		@Size(max = 50) String gst3B,
		@NotBlank(message = "Please enter Remark.")
		@jakarta.validation.constraints.Size(max = 500, message = "Remark can be at most 500 characters.") String remark,
		@NotNull(message = "Requester is required.") Long requestedBy) {
}
