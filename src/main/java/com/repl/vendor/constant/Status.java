package com.repl.vendor.constant;

import com.repl.vendor.exception.ApiException;

import java.util.Arrays;

/**
 * The status codes stored in the database, given names.
 *
 *   vas_vendor_request.vendor_status / vendor_exiting_status   0 pending, 1 approved, 2 rejected
 *   vas_approval_action_grid.approval_action (and the existing-vendor grid)
 *       0 pending, 1 approved, 2 rejected, 3 superseded (an old rejection later approved)
 *       plus the employee's own history rows (level 0, see ApprovalAction):
 *       11 sent, -1 re-submitted
 *   masters (status columns)                                    1 active, 0 inactive
 */
public enum Status {
	PENDING(0), APPROVED(1), REJECTED(2), SUPERSEDED(3);

	public static final int ACTIVE = 1;
	public static final int INACTIVE = 0;

	private final int code;

	Status(int code) {
		this.code = code;
	}

	public int code() {
		return code;
	}

	public static Status of(int code) {
		return Arrays.stream(values()).filter(s -> s.code == code).findFirst()
				.orElseThrow(() -> ApiException.badRequest("Unknown status " + code + "."));
	}

	/** Parses "pending" / "APPROVED" / "1" etc. from a query parameter. */
	public static Status parse(String value) {
		if (value == null || value.isBlank()) {
			throw ApiException.badRequest("\"status\" is required.");
		}
		var v = value.trim();
		if (v.chars().allMatch(Character::isDigit)) {
			return of(Integer.parseInt(v));
		}
		return Arrays.stream(values()).filter(s -> s.name().equalsIgnoreCase(v)).findFirst()
				.orElseThrow(() -> ApiException.badRequest("Unknown status \"" + value + "\"."));
	}
}
