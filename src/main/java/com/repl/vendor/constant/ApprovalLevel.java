package com.repl.vendor.constant;

import java.util.Arrays;
import java.util.Optional;

import com.repl.vendor.exception.ApiException;

/**
 * The approval chain, as stored in approval_level_of / reporting_level.
 *
 *   Employee → 1 Category Head → 3 Higher Authority → 4 Budget Controller (final)
 *
 * Level 2 (Sourcing Head) was taken out of the live flow but still exists in old data; a
 * level-2 approval moves on to level 3, as it always did.
 */
public enum ApprovalLevel {

	CATEGORY_HEAD(1, true),
	SOURCING_HEAD(2, true),
	HIGHER_AUTHORITY(3, true),
	BUDGET_CONTROLLER(4, false);

	private final int code;
	/** true = the approver is set per category; false = one approver for every category. */
	private final boolean perCategory;

	ApprovalLevel(int code, boolean perCategory) {
		this.code = code;
		this.perCategory = perCategory;
	}

	public int code() {
		return code;
	}

	public boolean perCategory() {
		return perCategory;
	}

	/** The role (vas_role_mst name) a person needs in vas_user_role_access to act at this level. */
	public BuiltInRole role() {
		return switch (this) {
			case CATEGORY_HEAD -> BuiltInRole.CATEGORY_HEAD;
			case SOURCING_HEAD -> BuiltInRole.SOURCING_HEAD;
			case HIGHER_AUTHORITY -> BuiltInRole.HIGHER_AUTHORITY;
			case BUDGET_CONTROLLER -> BuiltInRole.BUDGET_CONTROLLER;
		};
	}

	/** The level a request moves to once this one approves; empty = this is the final step. */
	public Optional<ApprovalLevel> next() {
		return switch (this) {
			case CATEGORY_HEAD, SOURCING_HEAD -> Optional.of(HIGHER_AUTHORITY);
			case HIGHER_AUTHORITY -> Optional.of(BUDGET_CONTROLLER);
			case BUDGET_CONTROLLER -> Optional.empty();
		};
	}

	public static ApprovalLevel of(int code) {
		return Arrays.stream(values()).filter(l -> l.code == code).findFirst()
				.orElseThrow(() -> ApiException.badRequest("Unknown approval level " + code + "."));
	}
}
