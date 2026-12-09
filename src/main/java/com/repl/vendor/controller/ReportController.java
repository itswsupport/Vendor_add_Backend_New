package com.repl.vendor.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.response.ApiResponse;
import com.repl.vendor.dto.response.VendorRequestSummary;
import com.repl.vendor.security.AuthUser;
import com.repl.vendor.service.ReportService;

/**
 * Vendor Reports (old GET reports/list in CategoryHeadController).
 *
 *   GET /reports/vendor-requests?status=&categoryId=&fromDate=&toDate=
 *
 * Every parameter is optional; empty means "all", as on the old page:
 *   status      0/1/2 or pending/approved/rejected  (the old "10" / "all" = every status)
 *   categoryId  vas_category_mst id                 (the old "0" = every category)
 *   fromDate    GST R1 month, exact text, e.g. "November,2025"
 *   toDate      GST 3B month, exact text
 */
@RestController
@RequestMapping("/reports")
public class ReportController {

	private final ReportService service;

	public ReportController(ReportService service) {
		this.service = service;
	}

	@GetMapping("/vendor-requests")
	public ResponseEntity<ApiResponse<List<VendorRequestSummary>>> vendorRequests(
			@RequestParam(required = false) String status, @RequestParam(required = false) Integer categoryId,
			@RequestParam(required = false) String fromDate, @RequestParam(required = false) String toDate,
			AuthUser user) {
		// Only VENDOR-REPORT holders get here (AuthInterceptor); rows are limited to their scope.
		return ApiResponse.ok(service.vendorRequests(user.empCode(), statusOrAll(status),
				categoryId == null || categoryId == 0 ? null : categoryId, fromDate, toDate));
	}

	private static Status statusOrAll(String status) {
		if (status == null || status.isBlank() || "10".equals(status.trim()) || "all".equalsIgnoreCase(status.trim())) {
			return null;
		}
		return Status.parse(status);
	}
}
