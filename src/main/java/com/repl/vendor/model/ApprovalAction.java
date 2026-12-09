package com.repl.vendor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * vas_approval_action_grid — one approver's step on a vendor request.
 * A pending row (action 0) is created for the next approver whenever the request moves on.
 */
@Entity
@Table(name = "vas_approval_action_grid")
public non-sealed class ApprovalAction implements ActionRow {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;

	@Column(name = "vendor_addition_id")
	private Long requestId;

	/** The approver's emp_code. */
	@Column(name = "approval_action_autho")
	private Long approverCode;

	@Column(name = "approval_level_of")
	private Integer level;

	/**
	 * 11 sent by the employee, -1 re-submitted by the employee,
	 * 0 pending, 1 approved, 2 rejected, 3 superseded, 4 skipped (no approver in Login Access).
	 */
	@Column(name = "approval_action")
	private Integer action;

	/** approval_action of the row written when the employee sends a new request. */
	public static final int SENT = 11;
	/** approval_action of the row written when the employee re-submits a rejected request. */
	public static final int RESUBMITTED = -1;
	/**
	 * approval_action of the row written when the employee edits an APPROVED vendor and sends it
	 * for approval again ("RESUBMIT FOR APPROVAL").
	 */
	public static final int RESUBMIT_FOR_APPROVAL = 12;
	/**
	 * approval_level_of of the employee's own rows: not an approval level.
	 *   11 sent | 0 rejected, now pending in the employee's login | -1 re-submitted
	 */
	public static final int EMPLOYEE_LEVEL = 0;
	/**
	 * approval_action of a level passed over because Login Access has no active approver for it
	 * (dynamic flow). approval_action_autho is NULL; the comment says why.
	 */
	public static final int SKIPPED = 4;

	/** The record that a level was skipped (no approver in Login Access), stamped now. */
	public static ApprovalAction skipped(long requestId, int level, String reason, String date, String time) {
		var a = new ApprovalAction();
		a.requestId = requestId;
		a.level = level;
		a.action = SKIPPED;
		a.comment = reason;
		a.actionDate = date;
		a.actionTime = time;
		return a;
	}

	@Column(name = "approval_comment")
	private String comment;

	@Column(name = "approval_action_date")
	private String actionDate;

	@Column(name = "approval_action_time")
	private String actionTime;

	protected ApprovalAction() {
	}

	/** A new pending step for {@code approverCode} at {@code level}. */
	public static ApprovalAction pending(long requestId, long approverCode, int level) {
		var a = new ApprovalAction();
		a.requestId = requestId;
		a.approverCode = approverCode;
		a.level = level;
		a.action = 0;
		return a;
	}

	/**
	 * The record that the employee sent a new request:
	 * action 11, the employee's emp_code, level 0, stamped with the date and time.
	 * No comment (approval_comment stays NULL).
	 */
	public static ApprovalAction sent(long requestId, long employeeCode, String date, String time) {
		return employeeStep(requestId, employeeCode, SENT, null, date, time);
	}

	/**
	 * The record that the employee corrected and re-submitted a rejected request:
	 * action -1, the employee's emp_code, level 0, the employee's own re-submit reason,
	 * stamped with the date and time.
	 */
	public static ApprovalAction resubmitted(long requestId, long employeeCode, String comment, String date,
			String time) {
		return employeeStep(requestId, employeeCode, RESUBMITTED, comment, date, time);
	}

	/**
	 * The record that the employee edited an approved vendor and sent it for approval again:
	 * action 12, the employee's emp_code, level 0, the employee's edit reason, date + time.
	 */
	public static ApprovalAction resubmitForApproval(long requestId, long employeeCode, String comment, String date,
			String time) {
		return employeeStep(requestId, employeeCode, RESUBMIT_FOR_APPROVAL, comment, date, time);
	}

	private static ApprovalAction employeeStep(long requestId, long employeeCode, int action, String comment,
			String date, String time) {
		var a = new ApprovalAction();
		a.requestId = requestId;
		a.approverCode = employeeCode;
		a.level = EMPLOYEE_LEVEL;
		a.action = action;
		a.comment = comment;
		a.actionDate = date;
		a.actionTime = time;
		return a;
	}

	@Override public Long getId() { return id; }
	@Override public Long getRequestId() { return requestId; }
	@Override public Long getApproverCode() { return approverCode; }
	@Override public Integer getLevel() { return level; }
	@Override public Integer getAction() { return action; }
	@Override public void setAction(Integer action) { this.action = action; }
	@Override public String getComment() { return comment; }
	@Override public void setComment(String comment) { this.comment = comment; }
	@Override public String getActionDate() { return actionDate; }
	@Override public void setActionDate(String actionDate) { this.actionDate = actionDate; }
	@Override public String getActionTime() { return actionTime; }
	@Override public void setActionTime(String actionTime) { this.actionTime = actionTime; }
}
