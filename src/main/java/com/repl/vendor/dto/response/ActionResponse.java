package com.repl.vendor.dto.response;

import com.repl.vendor.model.ActionRow;
import com.repl.vendor.model.Employee;

/** One approval-history step. action: 0 pending, 1 approved, 2 rejected, 3 superseded. */
public record ActionResponse(Long id, Integer level, Long approverCode, String approverName, Integer action,
		String comment, String actionDate, String actionTime) {

	public static ActionResponse of(ActionRow a, Employee approver) {
		return new ActionResponse(a.getId(), a.getLevel(), a.getApproverCode(),
				approver == null ? null : approver.fullName(), a.getAction(), a.getComment(), a.getActionDate(),
				a.getActionTime());
	}
}
