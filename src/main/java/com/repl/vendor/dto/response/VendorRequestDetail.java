package com.repl.vendor.dto.response;

import java.util.List;
import java.util.Map;

/**
 * Everything about one vendor request.
 *
 * documents: document key → file name (null = nothing attached). Files are downloaded from
 * GET /vendor-requests/{id}/documents/{fileName}.
 *
 * approvalLevels: the levels the request's category goes through now, in order ([1, 3, 4] = all
 * three; see ApprovalFlow). The LAST one is the final approval, where the Vendor / Customer Code
 * is entered.
 */
public record VendorRequestDetail(VendorRequestSummary summary, String vendorEmail, String gstApplicable,
		String remark, String regTime, String updateVendorDate, String existingComment, EmployeeDetail requester,
		Map<String, String> documents, List<ActionResponse> approvals, List<ActionResponse> existingApprovals,
		List<Integer> approvalLevels) {
}
