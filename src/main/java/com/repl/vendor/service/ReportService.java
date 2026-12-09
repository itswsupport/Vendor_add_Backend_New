package com.repl.vendor.service;

import java.util.List;

import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.response.VendorRequestSummary;

/** Vendor reports, for VENDOR-REPORT holders, limited to their Login Access scope. */
public interface ReportService {

	/**
	 * The requests in the viewer's VENDOR-REPORT scope. Every filter is optional (null = no filter).
	 *
	 * @param viewer the signed-in employee (must hold VENDOR-REPORT — checked by AuthInterceptor)
	 */
	List<VendorRequestSummary> vendorRequests(long viewer, Status status, Integer categoryId, String gstR1,
			String gst3B);

	/** Whether this request is inside the viewer's VENDOR-REPORT scope (opening it from the report). */
	boolean inScope(long viewer, long requestId);
}
