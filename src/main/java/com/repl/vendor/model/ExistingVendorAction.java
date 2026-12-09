package com.repl.vendor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * vas_exiting_action_grid — the budget controller's step on an existing-vendor update request.
 * (The table keeps its original "exiting" spelling.)
 */
@Entity
@Table(name = "vas_exiting_action_grid")
public non-sealed class ExistingVendorAction implements ActionRow {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;

	@Column(name = "vendor_request_id")
	private Long requestId;

	@Column(name = "approval_action_autho")
	private Long approverCode;

	@Column(name = "approval_level_of")
	private Integer level;

	/** 0 pending, 1 approved, 2 rejected. */
	@Column(name = "approval_action")
	private Integer action;

	@Column(name = "approval_comment")
	private String comment;

	@Column(name = "approval_action_date")
	private String actionDate;

	@Column(name = "approval_action_time")
	private String actionTime;

	protected ExistingVendorAction() {
	}

	public static ExistingVendorAction pending(long requestId, long approverCode, int level) {
		var a = new ExistingVendorAction();
		a.requestId = requestId;
		a.approverCode = approverCode;
		a.level = level;
		a.action = 0;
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
