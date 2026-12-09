package com.repl.vendor.model;

/**
 * What the two approval-history tables have in common — so recording a decision and turning
 * a row into a response is written once for both.
 *
 * Sealed: only these two tables are action rows.
 */
public sealed interface ActionRow permits ApprovalAction, ExistingVendorAction {

	Long getId();
	Long getRequestId();
	Long getApproverCode();
	Integer getLevel();
	Integer getAction();
	void setAction(Integer action);
	String getComment();
	void setComment(String comment);
	String getActionDate();
	void setActionDate(String actionDate);
	String getActionTime();
	void setActionTime(String actionTime);
}
