package com.repl.vendor.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.repl.vendor.config.AppProperties;
import com.repl.vendor.constant.ApprovalFlow;
import com.repl.vendor.constant.ApprovalLevel;
import com.repl.vendor.constant.DocumentType;
import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.request.VendorRequestForm;
import com.repl.vendor.dto.request.VendorResubmitForm;
import com.repl.vendor.dto.response.ActionResponse;
import com.repl.vendor.dto.response.EmployeeDetail;
import com.repl.vendor.dto.response.VendorRequestDetail;
import com.repl.vendor.dto.response.VendorRequestSummary;
import com.repl.vendor.exception.ApiException;
import com.repl.vendor.model.ActionRow;
import com.repl.vendor.model.ApprovalAction;
import com.repl.vendor.model.Category;
import com.repl.vendor.model.Employee;
import com.repl.vendor.model.SubCategory;
import com.repl.vendor.model.VendorRequest;
import com.repl.vendor.repository.ApprovalActionRepository;
import com.repl.vendor.repository.CategoryRepository;
import com.repl.vendor.repository.EmployeeRepository;
import com.repl.vendor.repository.ExistingVendorActionRepository;
import com.repl.vendor.repository.SubCategoryRepository;
import com.repl.vendor.repository.VendorRequestRepository;
import com.repl.vendor.service.FileStorageService;
import com.repl.vendor.service.MailService;
import com.repl.vendor.service.VendorRequestService;
import com.repl.vendor.util.MailTemplates;
import com.repl.vendor.util.Stamp;

/**
 * Port of the old EmployeeServiceImpl (insertSendVendorReq, updateVendorDetails, userPendingList,
 * vendorDetailsById) and EmployeeController#fileDownload, onto the same db_ems tables:
 *
 *   vas_vendor_request          the request (status 0 pending, 1 approved, 2 rejected)
 *   vas_approval_action_grid    one row per approver step (action 0 = waiting for that approver)
 *   vas_user_role_access        Login Access: who approves (role + plant + category + sub category)
 *
 * Flow on send: the level-1 approver (Category Head) is looked up in Login Access by the request's
 * category, sub category and the requester's plant (LoginAccessApprovers); if none is set the
 * request is refused. A pending level-1 step is opened.
 *
 * Mail: as the old code, the approver the request is now pending with gets a mail (see
 * "EMAIL START" below). MailServiceImpl prints it in the console; the real send is commented out.
 */
@Service
@Transactional(readOnly = true)
public class VendorRequestServiceImpl implements VendorRequestService {

	private static final Logger log = LoggerFactory.getLogger(VendorRequestServiceImpl.class);

	private final VendorRequestRepository requests;
	private final ApprovalActionRepository approvals;
	private final ExistingVendorActionRepository existingApprovals;
	private final LoginAccessApprovers approvers;
	private final CategoryRepository categories;
	private final SubCategoryRepository subCategories;
	private final EmployeeRepository employees;
	private final FileStorageService files;
	private final VendorAdditionNumbers numbers;
	private final MailService mailService;
	private final AppProperties props;

	public VendorRequestServiceImpl(VendorRequestRepository requests, ApprovalActionRepository approvals,
			ExistingVendorActionRepository existingApprovals, LoginAccessApprovers approvers,
			CategoryRepository categories, SubCategoryRepository subCategories, EmployeeRepository employees,
			FileStorageService files, VendorAdditionNumbers numbers, MailService mailService, AppProperties props) {
		this.numbers = numbers;
		this.mailService = mailService;
		this.props = props;
		this.requests = requests;
		this.approvals = approvals;
		this.existingApprovals = existingApprovals;
		this.approvers = approvers;
		this.categories = categories;
		this.subCategories = subCategories;
		this.employees = employees;
		this.files = files;
	}

	// ------------------------------------------------------------------------------------------
	// Send
	// ------------------------------------------------------------------------------------------

	@Override
	@Transactional
	public VendorRequestSummary create(VendorRequestForm form, Map<String, MultipartFile> uploads) {
		var requester = employees.findFirstByEmpCode(form.requestedBy())
				.orElseThrow(() -> ApiException.badRequest("Requester " + form.requestedBy() + " not found."));
		var category = activeCategory(form.categoryId());
		var sub = subCategoryOf(form.subCategoryId(), category);
		boolean gst = isYes(form.gstApplicable());
		requireGstMonths(gst, form.gstR1(), form.gst3B());

		// Dynamic flow (see ApprovalFlow): the FIRST level that has an approver in Login Access for
		// this category + sub category + the requester's plant; levels before it are skipped. No
		// level with an approver = the request cannot be sent (checked before anything is stored).
		var route = approvers.route(requester.getEmpCode(), form.categoryId(), category.getName(),
				Math.toIntExact(sub.getId()), sub.getName(), ApprovalAction.EMPLOYEE_LEVEL);
		var firstLevel = route.level().orElseThrow(() -> LoginAccessApprovers.noApprover(route));
		long approver = route.approver();

		var attached = attachedFiles(uploads, gst, form.categoryId());
		var missing = Stream.of(DocumentType.values())
				.filter(d -> d.requiredFor(gst, form.categoryId()) && !attached.containsKey(d))
				.map(DocumentType::label)
				.toList();
		if (!missing.isEmpty()) {
			throw ApiException.badRequest("Please attach: " + String.join(", ", missing) + ".");
		}

		var stamp = Stamp.now();
		var request = new VendorRequest();
		request.setVendorName(form.vendorName().trim());
		request.setVendorEmail(form.vendorEmail().trim());
		request.setCategoryId(form.categoryId());
		request.setSubCategoryId(Math.toIntExact(sub.getId()));
		request.setGstApplicable(gst ? "YES" : "NO");
		request.setSupplierType(form.supplierType());
		request.setGstR1(gst ? blankToNull(form.gstR1()) : null);
		request.setGst3B(gst ? blankToNull(form.gst3B()) : null);
		request.setRemark(form.remark().trim());
		request.setRequestedBy(requester.getEmpCode());
		request.setRegDate(stamp.date());
		request.setRegTime(stamp.time());
		request.setStatus(Status.PENDING.code());
		request.setExistingStatus(0);
		for (var d : DocumentType.values()) {
			d.clear(request); // "Null" until a file is stored, as old rows have it
		}
		// The Vendor Addition No. (VA26CA001): given once here, kept on re-submit.
		request.setVendorAdditionNo(numbers.next(category.getName(), stamp.date()));
		try {
			request = requests.saveAndFlush(request); // the id names the upload folder
		} catch (org.springframework.dao.DataIntegrityViolationException e) {
			// The unique key on vendor_addition_no: another request in this category took the same
			// number at the same instant. Nothing is saved; sending again gets the next number.
			log.warn("Vendor Addition No. {} was taken at the same moment", request.getVendorAdditionNo(), e);
			throw ApiException.conflict("Another request was sent at the same moment. Please submit again.");
		}

		long id = request.getId();
		for (var e : attached.entrySet()) {
			e.getKey().store(request, files.store(id, e.getValue()));
		}
		requests.save(request);

		// 1) Record who sent it: action 11, the employee's code, level 0, date + time.
		approvals.save(ApprovalAction.sent(id, requester.getEmpCode(), stamp.date(), stamp.time()));
		// 2) The levels skipped (no approver in Login Access), then the first approver.
		recordSkips(id, route, stamp);
		approvals.save(ApprovalAction.pending(id, approver, firstLevel.code()));
		log.info("Vendor request {} ({}) sent by {} -> level {} approver {}", id, request.getVendorAdditionNo(),
				requester.getEmpCode(), firstLevel.code(), approver);

		//EMAIL START — new request: TO the first approver (it is now pending with them),
		// REPLY-TO the employee who sent it. Printed in the console; the real send is commented out
		// in MailServiceImpl.
		var firstApprover = employees.findFirstByEmpCode(approver).orElse(null);
		String plant = requester.getPlant() == null ? "" : requester.getPlant().getCode();
		String intro = "We need to add the supplier <b>" + MailTemplates.esc(request.getVendorName())
				+ "</b> for plant <b>" + MailTemplates.esc(plant) + "</b>. Please review and approve the request.";
		var rows = MailTemplates.requestRows(request, requester,
				new MailTemplates.Row("Now Pending With", ApprovalFlow.label(firstLevel) + " - " + nameOf(firstApprover, approver)));
		mailService.send(new MailService.Mail(firstApprover == null ? null : firstApprover.getEmail(), null,
				requester.getEmail(),
				"Vendor Addition Request from Mr./Ms. " + requester.fullName(),
				MailTemplates.page(intro, rows, props.mail().portalLink(), requester.fullName())));
		//EMAIL END

		return VendorRequestSummary.of(reload(id), requester);
	}

	// ------------------------------------------------------------------------------------------
	// Re-submit after a rejection
	// ------------------------------------------------------------------------------------------

	@Override
	@Transactional
	public VendorRequestSummary resubmit(long id, VendorResubmitForm form, Map<String, MultipartFile> uploads,
			Long actor) {
		var request = reload(id);
		if (actor != null && !actor.equals(request.getRequestedBy())) {
			throw ApiException.forbidden("Only the employee who raised this request can re-submit it.");
		}
		// Rejected: corrected and re-submitted. Approved: the vendor changed later (name, address,
		// turnover …) — the edited request goes through the approval flow again the same way.
		boolean editOfApproved = Objects.equals(request.getStatus(), Status.APPROVED.code());
		if (!editOfApproved && !Objects.equals(request.getStatus(), Status.REJECTED.code())) {
			throw ApiException.conflict("Only a rejected or approved request can be edited and sent again. "
					+ "This request is still pending approval.");
		}
		// A pending APPROVER step already open = it was re-submitted already (e.g. a double click).
		// The employee's own pending row (level 0) is not counted: it is the one being closed now.
		if (approvals.existsByRequestIdAndActionAndLevelNot(id, Status.PENDING.code(), ApprovalAction.EMPLOYEE_LEVEL)) {
			throw ApiException.conflict("This request has already been re-submitted.");
		}

		var category = request.getCategory();
		if (category == null) {
			throw ApiException.conflict("The category of this request no longer exists. Please contact the IT team.");
		}
		var sub = subCategoryOf(form.subCategoryId(), category);
		boolean gst = isYes(form.gstApplicable());
		requireGstMonths(gst, form.gstR1(), form.gst3B());

		// Whoever rejected it (Category Head, Higher Authority or Budget Controller), the corrected
		// request starts the whole flow again: Category Head → Higher Authority → Budget Controller.
		// The Category Head is looked up in Login Access BEFORE anything is changed or stored, so a
		// missing one leaves the request rejected and untouched.
		// (Dynamic flow: the round starts at the first level that has an approver in Login Access
		// NOW; levels before it are skipped. None = refused, the request stays rejected.)
		var route = approvers.route(request.getRequestedBy(), request.getCategoryId(), category.getName(),
				Math.toIntExact(sub.getId()), sub.getName(), ApprovalAction.EMPLOYEE_LEVEL);
		var firstLevel = route.level().orElseThrow(() -> LoginAccessApprovers.noApprover(route));
		long approver = route.approver();

		request.setVendorName(form.vendorName().trim());
		request.setVendorEmail(form.vendorEmail().trim());
		request.setSubCategoryId(Math.toIntExact(sub.getId()));
		request.setGstApplicable(gst ? "YES" : "NO");
		if (form.supplierType() != null && !form.supplierType().isBlank()) {
			request.setSupplierType(form.supplierType());
		}
		request.setGstR1(gst ? blankToNull(form.gstR1()) : null);
		request.setGst3B(gst ? blankToNull(form.gst3B()) : null);
		request.setRemark(form.remark().trim());

		// Replace only the attachments that were sent; drop the ones that no longer apply
		// (GST YES clears the non-GST declaration, GST NO clears the GST files).
		for (var e : attachedFiles(uploads, gst, request.getCategoryId()).entrySet()) {
			e.getKey().store(request, files.store(id, e.getValue()));
		}
		for (var d : DocumentType.values()) {
			if (!d.appliesTo(gst, request.getCategoryId())) {
				d.clear(request);
			}
		}
		var missing = Stream.of(DocumentType.values())
				.filter(d -> d.requiredFor(gst, request.getCategoryId()) && !d.isAttached(request))
				.map(DocumentType::label)
				.toList();
		if (!missing.isEmpty()) {
			throw ApiException.badRequest("Please attach: " + String.join(", ", missing) + ".");
		}

		request.setStatus(Status.PENDING.code());
		requests.save(request);
		// Earlier steps stay as they are: they are the history of the previous round(s).
		// 1) Record the re-submit itself: action -1, the employee's code, level 0, date + time.
		//    The employee's pending row written on reject is closed as that record; a request
		//    rejected before that row existed gets a new -1 row instead.
		//    The comment is the reason the employee typed (mandatory, checked by the form).
		var stamp = Stamp.now();
		var reason = form.resubmitComment().trim();
		var waiting = editOfApproved ? java.util.Optional.<ApprovalAction>empty()
				: approvals.findFirstByRequestIdAndApproverCodeAndLevelAndActionOrderByIdDesc(id,
						request.getRequestedBy(), ApprovalAction.EMPLOYEE_LEVEL, Status.PENDING.code());
		if (editOfApproved) {
			// Edit of an approved vendor: action 12 "RESUBMIT FOR APPROVAL".
			approvals.save(ApprovalAction.resubmitForApproval(id, request.getRequestedBy(), reason, stamp.date(),
					stamp.time()));
		} else if (waiting.isPresent()) {
			var row = waiting.get();
			row.setAction(ApprovalAction.RESUBMITTED);
			row.setComment(reason);
			row.setActionDate(stamp.date());
			row.setActionTime(stamp.time());
			approvals.save(row);
		} else {
			approvals.save(ApprovalAction.resubmitted(id, request.getRequestedBy(), reason, stamp.date(),
					stamp.time()));
		}
		// 2) The new round: the levels skipped, then the first level that has an approver.
		recordSkips(id, route, stamp);
		approvals.save(ApprovalAction.pending(id, approver, firstLevel.code()));
		log.info("Vendor request {} {} by {} -> starts again at level {} approver {}", id,
				editOfApproved ? "edited after approval" : "re-submitted", request.getRequestedBy(), firstLevel.code(),
				approver);

		var requester = employees.findFirstByEmpCode(request.getRequestedBy()).orElse(null);

		//EMAIL START — re-submitted (or approved vendor edited): the flow starts again, so the mail
		// goes TO the first approver of the new round (it is now pending with them), REPLY-TO the
		// employee. Printed in the console; the real send is commented out in MailServiceImpl.
		var firstApprover = employees.findFirstByEmpCode(approver).orElse(null);
		String intro = editOfApproved
				? "The approved vendor <b>" + MailTemplates.esc(request.getVendorName())
						+ "</b> has been edited and sent for approval again. Please review and approve the changes."
				: "The vendor addition request for the supplier <b>" + MailTemplates.esc(request.getVendorName())
						+ "</b> has been re-submitted with the required changes. Please review and approve the request.";
		var rows = MailTemplates.requestRows(request, requester,
				new MailTemplates.Row(editOfApproved ? "Edit Reason" : "Re-submit Reason", reason),
				new MailTemplates.Row("Now Pending With", ApprovalFlow.label(firstLevel) + " - " + nameOf(firstApprover, approver)));
		String who = MailTemplates.personName(requester, request.getRequestedBy());
		mailService.send(new MailService.Mail(firstApprover == null ? null : firstApprover.getEmail(), null,
				requester == null ? null : requester.getEmail(),
				(editOfApproved ? "Approved Vendor Edited and Resubmitted for Approval by Mr./Ms. "
						: "Re-submitted Vendor Addition Request from Mr./Ms. ") + who,
				MailTemplates.page(intro, rows, props.mail().portalLink(), who)));
		//EMAIL END

		return VendorRequestSummary.of(request, requester);
	}

	// ------------------------------------------------------------------------------------------
	// Lists and details
	// ------------------------------------------------------------------------------------------

	@Override
	public List<VendorRequestSummary> myRequests(long empCode, Status status) {
		// DTO projections: the list columns only, and the employee's name / plant / department once.
		var rows = requests.findMySummaries(empCode, status.code());
		if (rows.isEmpty()) {
			return rows;
		}
		var requester = employees.findRequesters(List.of(empCode)).stream().findFirst().orElse(null);
		return rows.stream().map(r -> r.withRequester(requester)).toList();
	}

	@Override
	public VendorRequestDetail details(long id) {
		var request = reload(id);
		var requester = employees.findFirstByEmpCode(request.getRequestedBy()).orElse(null);

		List<? extends ActionRow> steps = approvals.findByRequestIdOrderByIdAsc(id);
		List<? extends ActionRow> existingSteps = existingApprovals.findByRequestIdOrderByIdAsc(id);
		var names = approverNames(Stream.concat(steps.stream(), existingSteps.stream()).toList());

		var documents = new LinkedHashMap<String, String>();
		for (var d : DocumentType.values()) {
			documents.put(d.key(), d.fileName(request)); // null = nothing attached
		}

		return new VendorRequestDetail(VendorRequestSummary.of(request, requester), request.getVendorEmail(),
				request.getGstApplicable(), request.getRemark(), request.getRegTime(), request.getUpdateVendorDate(),
				request.getExistingComment(), EmployeeDetail.of(requester), documents,
				// A SKIPPED step has no approver (NULL code): no name to look up.
				steps.stream().map(a -> ActionResponse.of(a, nameOf(names, a))).toList(),
				existingSteps.stream().map(a -> ActionResponse.of(a, nameOf(names, a))).toList(),
				approvers.activeLevels(request.getRequestedBy(), request.getCategoryId(), request.getSubCategoryId()));
	}

	/**
	 * Skipped levels are NOT written to the Approval History (user's decision, 2026-12-02): the
	 * request simply goes straight to the first approver who is set. Only logged.
	 */
	private void recordSkips(long id, LoginAccessApprovers.Route route, Stamp stamp) {
		route.skipped().forEach(s -> log.info("Request {}: {}", id, s.reason()));
	}

	@Override
	public Resource document(long id, String fileName) {
		if (!requests.existsById(id)) {
			throw ApiException.notFound("Vendor request " + id);
		}
		return files.load(id, fileName);
	}

	@Override
	public Long requesterOf(long id) {
		return requests.findById(id)
				.map(VendorRequest::getRequestedBy)
				.orElseThrow(() -> ApiException.notFound("Vendor request " + id));
	}

	// ------------------------------------------------------------------------------------------
	// Helpers
	// ------------------------------------------------------------------------------------------

	private VendorRequest reload(long id) {
		return requests.findWithCategoryById(id).orElseThrow(() -> ApiException.notFound("Vendor request " + id));
	}

	/**
	 * The number the next request in this category would get, shown on the form once a category
	 * and sub category are picked. Only a preview: the number is given when the request is sent,
	 * so it can move on by one if someone else sends a request in the same category first.
	 */
	@Override
	@Transactional(readOnly = true)
	public String nextAdditionNo(Integer categoryId) {
		var category = activeCategory(categoryId);
		return numbers.next(category.getName(), Stamp.now().date());
	}

	private Category activeCategory(Integer categoryId) {
		var category = categories.findById(categoryId.longValue())
				.orElseThrow(() -> ApiException.badRequest("Category not found."));
		if (Objects.equals(category.getStatus(), Status.INACTIVE)) {
			throw ApiException.badRequest("Category \"" + category.getName().trim() + "\" is inactive.");
		}
		return category;
	}

	private SubCategory subCategoryOf(Integer subCategoryId, Category category) {
		var sub = subCategories.findById(subCategoryId.longValue())
				.orElseThrow(() -> ApiException.badRequest("Sub Category not found."));
		if (category == null || !Objects.equals(sub.getCategoryId(), category.getId())) {
			throw ApiException.badRequest("The Sub Category does not belong to the selected Category.");
		}
		if (Objects.equals(sub.getStatus(), Status.INACTIVE)) {
			throw ApiException.badRequest("Sub Category \"" + sub.getName().trim() + "\" is inactive.");
		}
		return sub;
	}

	/**
	 * The non-empty uploads that belong on this request, by document type. Parts that are empty,
	 * unknown or do not apply (e.g. GST files on a non-GST request) are ignored.
	 */
	private static Map<DocumentType, MultipartFile> attachedFiles(Map<String, MultipartFile> uploads, boolean gst,
			Integer categoryId) {
		var out = new LinkedHashMap<DocumentType, MultipartFile>();
		if (uploads == null) {
			return out;
		}
		for (var e : uploads.entrySet()) {
			var file = e.getValue();
			if (file == null || file.isEmpty() || file.getOriginalFilename() == null
					|| file.getOriginalFilename().isBlank()) {
				continue;
			}
			DocumentType.byKey(e.getKey())
					.filter(d -> d.appliesTo(gst, categoryId))
					.ifPresent(d -> out.put(d, file));
		}
		return out;
	}

	private static Employee nameOf(Map<Long, Employee> names, ActionRow step) {
		return step.getApproverCode() == null ? null : names.get(step.getApproverCode());
	}

	private Map<Long, Employee> approverNames(List<? extends ActionRow> steps) {
		var codes = steps.stream().map(ActionRow::getApproverCode).filter(Objects::nonNull).distinct().toList();
		if (codes.isEmpty()) {
			return Map.of();
		}
		return employees.findByEmpCodeIn(codes).stream()
				.collect(Collectors.toMap(Employee::getEmpCode, Function.identity(), (a, b) -> a));
	}

	private static void requireGstMonths(boolean gst, String gstR1, String gst3B) {
		if (!gst) {
			return;
		}
		var missing = new ArrayList<String>();
		if (gstR1 == null || gstR1.isBlank()) missing.add("GST R1");
		if (gst3B == null || gst3B.isBlank()) missing.add("GST 3B");
		if (!missing.isEmpty()) {
			throw ApiException.badRequest("Please select " + String.join(" and ", missing) + ".");
		}
	}

	private static boolean isYes(String value) {
		return "YES".equalsIgnoreCase(value == null ? "" : value.trim());
	}

	private static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s.trim();
	}

	/** "First Last (code)" for the mails; just the code when the employee is not found. */
	private static String nameOf(Employee e, long code) {
		return e == null ? "Employee " + code : e.fullName() + " (" + code + ")";
	}
}
