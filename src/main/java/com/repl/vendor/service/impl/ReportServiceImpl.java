package com.repl.vendor.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.response.RequesterInfo;
import com.repl.vendor.dto.response.VendorRequestSummary;
import com.repl.vendor.exception.ApiException;
import com.repl.vendor.repository.EmployeeRepository;
import com.repl.vendor.repository.VendorRequestRepository;
import com.repl.vendor.service.ReportService;

/**
 * Port of the old CategoryHeadServiceImpl#getReportsList + VendorActionDao#getReportsList (the
 * Vendor Reports page, setting/vendor_reports.jsp), on the same table: vas_vendor_request with
 * the requester (emp_details_mst), plant, category and sub category.
 *
 * Who and what (new): a VENDOR-REPORT holder (their row's plants / categories / sub categories),
 * or ADMIN / MD / JMD (their row's plants) — see ReportAccess. The old page showed every
 * request to every approver / admin / MD.
 *
 * Same rows as the old query otherwise, with two old bugs left behind:
 *   - every chosen filter is applied (the old code dropped the status when Status + Category +
 *     To Date were chosen together);
 *   - no password or other login data is sent (the old rows carried the whole employee).
 * A request whose requester is not in emp_details_mst is left out, as the old inner join did.
 */
@Service
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

	private final VendorRequestRepository requests;
	private final EmployeeRepository employees;
	private final ReportAccess access;

	public ReportServiceImpl(VendorRequestRepository requests, EmployeeRepository employees, ReportAccess access) {
		this.requests = requests;
		this.employees = employees;
		this.access = access;
	}

	@Override
	public List<VendorRequestSummary> vendorRequests(long viewer, Status status, Integer categoryId, String gstR1,
			String gst3B) {
		var scope = access.scopeOf(viewer);
		if (scope.isEmpty()) {
			// No usable row: removed / made Inactive since login, or no plant ticked in it (old rows).
			throw ApiException.forbidden("No plant is assigned to you in Login Access for Vendor Reports, "
					+ "or your access has been made inactive. Please contact the admin.");
		}
		// DTO projections: the report columns only, then the requesters in one more query.
		List<VendorRequestSummary> rows = requests.findReportSummaries(status == null ? null : status.code(),
				categoryId, blankToNull(gstR1), blankToNull(gst3B));
		var requesters = requestersByCode(rows.stream().map(VendorRequestSummary::requesterCode).toList());
		return rows.stream()
				.filter(r -> requesters.containsKey(r.requesterCode()))
				.map(r -> r.withRequester(requesters.get(r.requesterCode())))
				.filter(r -> scope.covers(r.plantCode(), r.categoryId(), r.subCategoryId()))
				.toList();
	}

	@Override
	public boolean inScope(long viewer, long requestId) {
		var v = requests.findById(requestId).orElseThrow(() -> ApiException.notFound("Vendor request " + requestId));
		var scope = access.scopeOf(viewer);
		if (scope.isEmpty() || v.getRequestedBy() == null) {
			return false;
		}
		return scope.covers(v, employees.findFirstByEmpCode(v.getRequestedBy()).orElse(null));
	}

	/** Name / plant / department of each requester, read as a DTO projection in one query. */
	private Map<Long, RequesterInfo> requestersByCode(List<Long> codes) {
		var distinct = codes.stream().filter(Objects::nonNull).distinct().toList();
		if (distinct.isEmpty()) {
			return Map.of();
		}
		return employees.findRequesters(distinct).stream()
				.collect(Collectors.toMap(RequesterInfo::empCode, Function.identity(), (a, b) -> a));
	}

	private static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s.trim();
	}
}
