package com.repl.vendor.controller;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.request.VendorRequestForm;
import com.repl.vendor.dto.request.VendorResubmitForm;
import com.repl.vendor.dto.response.ApiResponse;
import com.repl.vendor.dto.response.VendorRequestDetail;
import com.repl.vendor.dto.response.VendorRequestSummary;
import com.repl.vendor.exception.ApiException;
import com.repl.vendor.security.AuthUser;
import com.repl.vendor.service.ReportService;
import com.repl.vendor.service.VendorRequestService;

import jakarta.validation.Valid;

/**
 * The requester's vendor addition requests (old EmployeeController).
 *
 *   POST /vendor-requests                              send       (old POST employeeReq/save)
 *   POST /vendor-requests/{id}/resubmit                re-submit  (old POST employeeReq/update)
 *   GET  /vendor-requests/next-number?categoryId=      the next Vendor Addition No. (preview)
 *   GET  /vendor-requests/my?empCode=&status=          my list    (old GET  employee/pending/list)
 *   GET  /vendor-requests/{id}                         details    (old GET  vendorDetailsById)
 *   GET  /vendor-requests/{id}/documents/{fileName}    attachment (old GET  download/file)
 *
 * Send / re-submit are multipart/form-data: the text fields of {@link VendorRequestForm} plus
 * one file part per attachment, named by {@link com.repl.vendor.constant.DocumentType#key()}.
 * status accepts 0/1/2 or pending/approved/rejected.
 */
@RestController
@RequestMapping("/vendor-requests")
public class VendorRequestController {

	private final VendorRequestService service;
	private final ReportService reports;

	public VendorRequestController(VendorRequestService service, ReportService reports) {
		this.service = service;
		this.reports = reports;
	}

	/** A request can only be sent in the signed-in employee's own name. */
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ApiResponse<VendorRequestSummary>> create(@Valid @ModelAttribute VendorRequestForm form,
			@RequestParam Map<String, MultipartFile> files, AuthUser user) {
		if (!Objects.equals(form.requestedBy(), user.empCode())) {
			throw ApiException.forbidden("You can only send a request in your own name.");
		}
		return ApiResponse.created("Vendor request sent successfully.", service.create(form, files));
	}

	/** Only the employee who raised it (checked in the service against the signed-in employee). */
	@PostMapping(path = "/{id}/resubmit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ApiResponse<VendorRequestSummary>> resubmit(@PathVariable long id,
			@Valid @ModelAttribute VendorResubmitForm form, @RequestParam Map<String, MultipartFile> files,
			AuthUser user) {
		return ApiResponse.ok("Vendor request re-submitted successfully.",
				service.resubmit(id, form, files, user.empCode()));
	}

	/** The Vendor Addition No. the next request in this category would get — shown on the form. */
	@GetMapping("/next-number")
	public ResponseEntity<ApiResponse<String>> nextNumber(@RequestParam Integer categoryId) {
		return ApiResponse.ok(service.nextAdditionNo(categoryId));
	}

	@GetMapping("/my")
	public ResponseEntity<ApiResponse<List<VendorRequestSummary>>> my(@RequestParam long empCode,
			@RequestParam String status, AuthUser user) {
		if (empCode != user.empCode()) {
			throw ApiException.forbidden("You can only see your own requests.");
		}
		return ApiResponse.ok(service.myRequests(empCode, Status.parse(status)));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<VendorRequestDetail>> details(@PathVariable long id, AuthUser user) {
		var detail = service.details(id);
		requireCanSee(user, id, detail.summary().requesterCode());
		return ApiResponse.ok(detail);
	}

	/** PDFs and images open in the browser; anything else downloads. */
	@GetMapping("/{id}/documents/{fileName:.+}")
	public ResponseEntity<Resource> document(@PathVariable long id, @PathVariable String fileName, AuthUser user) {
		requireCanSee(user, id, service.requesterOf(id));
		var file = service.document(id, fileName);
		var type = MediaTypeFactory.getMediaType(file).orElse(MediaType.APPLICATION_OCTET_STREAM);
		boolean inline = type.equals(MediaType.APPLICATION_PDF) || "image".equals(type.getType());
		var disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
				.filename(file.getFilename())
				.build();
		return ResponseEntity.ok()
				.contentType(type)
				.header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
				.body(file);
	}

	/**
	 * A request (and its attachments) is seen by:
	 *   - the employee who raised it;
	 *   - anyone with a role other than EMPLOYEE / VENDOR-REPORT (approvers, admin, MD — they reach
	 *     it from their lists), as before;
	 *   - a VENDOR-REPORT holder, only when it is inside their report scope (plant / category /
	 *     sub category of their Login Access row).
	 */
	private void requireCanSee(AuthUser user, long id, Long requesterCode) {
		if (Objects.equals(requesterCode, user.empCode()) || user.hasStaffRole()) {
			return;
		}
		if (user.isReportViewer()) {
			if (reports.inScope(user.empCode(), id)) {
				return;
			}
			throw ApiException.forbidden("This request is outside your Vendor Report access "
					+ "(plant / category / sub category).");
		}
		throw ApiException.forbidden("You can only see your own requests.");
	}
}
