package com.repl.vendor.constant;

/** An approver's decision on a request. */
public enum Decision {
	APPROVE, REJECT;

	/** The status code stored in approval_action for this decision. */
	public Status status() {
		return switch (this) {
			case APPROVE -> Status.APPROVED;
			case REJECT -> Status.REJECTED;
		};
	}
}
