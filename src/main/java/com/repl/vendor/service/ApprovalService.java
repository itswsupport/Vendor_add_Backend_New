package com.repl.vendor.service;

import java.util.List;

import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.request.DecisionRequest;
import com.repl.vendor.dto.response.VendorRequestSummary;

/**
 * The approvers' side of a vendor request (old CategoryHeadController / CategoryHeadServiceImpl /
 * VendorActionDao): their lists and their decisions, for every level
 * (1 Category Head, 2 Sourcing Head, 3 Higher Authority, 4 Budget Controller).
 */
public interface ApprovalService {

	/**
	 * Requests on which this approver has a step at this level:
	 *   PENDING  - waiting for them (approval_action 0)
	 *   APPROVED - they approved (approval_action 1)
	 *   REJECTED - they rejected and the request is still rejected
	 */
	List<VendorRequestSummary> list(long approverCode, int level, Status status);

	/** Records the decision and moves the request on. Returns the message to show. */
	String decide(long requestId, DecisionRequest request, Long actor);
}
