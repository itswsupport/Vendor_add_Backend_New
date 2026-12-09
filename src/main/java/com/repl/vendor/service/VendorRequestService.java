package com.repl.vendor.service;

import java.util.List;
import java.util.Map;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.request.VendorRequestForm;
import com.repl.vendor.dto.request.VendorResubmitForm;
import com.repl.vendor.dto.response.VendorRequestDetail;
import com.repl.vendor.dto.response.VendorRequestSummary;

/**
 * The requester's side of a vendor addition request (old EmployeeController / EmployeeServiceImpl):
 * send, re-submit after a rejection, my lists by status, details, attachments.
 */
public interface VendorRequestService {

	/** Saves a new request with its attachments and opens the level-1 (Category Head) step. */
	VendorRequestSummary create(VendorRequestForm form, Map<String, MultipartFile> files);

	/** The Vendor Addition No. the next request in this category would get (VA26CA001) — a preview. */
	String nextAdditionNo(Integer categoryId);

	/** A rejected request corrected and sent back to the approver who rejected it. */
	VendorRequestSummary resubmit(long id, VendorResubmitForm form, Map<String, MultipartFile> files, Long actor);

	/** One employee's own requests in a status. */
	List<VendorRequestSummary> myRequests(long empCode, Status status);

	VendorRequestDetail details(long id);

	/** One stored attachment of a request. */
	Resource document(long id, String fileName);

	/** The emp_code of the employee who raised the request (who may see it). */
	Long requesterOf(long id);
}
