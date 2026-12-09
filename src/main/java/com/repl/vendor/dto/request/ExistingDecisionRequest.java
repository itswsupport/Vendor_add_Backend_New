package com.repl.vendor.dto.request;

import com.repl.vendor.constant.Decision;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** POST /existing-approvals/{requestId} — the budget controller decides an existing-vendor update. */
public record ExistingDecisionRequest(
		@NotNull(message = "Approver is required.") Long approverCode,
		@NotNull(message = "Choose Approve or Reject.") Decision decision,
		@Size(max = 500, message = "Comment can be at most 500 characters.") String comment) {
}
