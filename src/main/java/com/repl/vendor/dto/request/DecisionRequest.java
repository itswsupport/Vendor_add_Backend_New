package com.repl.vendor.dto.request;

import com.repl.vendor.constant.Decision;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * POST /approvals/{requestId} — an approver approves or rejects at their level.
 * vendorCode / customerCode are required when the FINAL approver (last level on for the category)
 * approves.
 *
 * finalStep: whether the screen treated this approval as the final one (it showed the Vendor /
 * Customer Code boxes). If the category's Approval Flow was changed after the page was opened,
 * this no longer matches and the approval is refused with "reload the page" — nothing is saved.
 * null (older screens) = not checked.
 */
public record DecisionRequest(
		@NotNull(message = "Approver is required.") Long approverCode,
		@NotNull(message = "Level is required.") @Min(1) @Max(4) Integer level,
		@NotNull(message = "Choose Approve or Reject.") Decision decision,
		@Size(max = 500, message = "Comment can be at most 500 characters.") String comment,
		@Size(max = 200) String vendorCode,
		@Size(max = 200) String customerCode,
		Boolean finalStep) {
}
