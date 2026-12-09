package com.repl.vendor.constant;

import java.util.List;

/**
 * Dynamic approval flow (since 2026-12-02), decided by LOGIN ACCESS.
 *
 *   The full chain   Employee → Approver-1 (level 1) → Approver-2 (level 3) → Approver-3 (level 4)
 *
 * A level with no active approver in Login Access for the request's category + sub category +
 * the requester's plant is SKIPPED (an "Approver-X — SKIPPED" row is written to the Approval
 * History), e.g.
 *     Approver-1 not set / inactive   →  Approver-2 → Approver-3
 *     Approver-2 not set / inactive   →  Approver-1 → Approver-3
 *     only Approver-2 set             →  Approver-2, who is then the final approver
 * The LAST level that has an approver gives the final approval (Vendor / Customer Code, vendor
 * added). No level with an approver = the request cannot be sent.
 *
 * Lookup in LoginAccessApprovers.route. (Level 2, Sourcing Head, is no longer used; an old
 * level-2 step moves on the same way.)
 */
public final class ApprovalFlow {

	/** The levels, in order. */
	public static final List<ApprovalLevel> CHAIN = List.of(ApprovalLevel.CATEGORY_HEAD,
			ApprovalLevel.HIGHER_AUTHORITY, ApprovalLevel.BUDGET_CONTROLLER);

	private ApprovalFlow() {
	}

	/** "Approver-1" … as people read it. */
	public static String label(ApprovalLevel level) {
		return switch (level) {
			case CATEGORY_HEAD -> "Approver-1";
			case SOURCING_HEAD -> "Sourcing Head";
			case HIGHER_AUTHORITY -> "Approver-2";
			case BUDGET_CONTROLLER -> "Approver-3";
		};
	}
}
