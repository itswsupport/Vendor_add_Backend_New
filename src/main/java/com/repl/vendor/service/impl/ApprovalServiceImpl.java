package com.repl.vendor.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.repl.vendor.config.AppProperties;
import com.repl.vendor.constant.ApprovalFlow;
import com.repl.vendor.constant.ApprovalLevel;
import com.repl.vendor.constant.Decision;
import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.request.DecisionRequest;
import com.repl.vendor.dto.response.RequesterInfo;
import com.repl.vendor.dto.response.VendorRequestSummary;
import com.repl.vendor.exception.ApiException;
import com.repl.vendor.model.ApprovalAction;
import com.repl.vendor.model.Employee;
import com.repl.vendor.model.Supplier;
import com.repl.vendor.model.VendorRequest;
import com.repl.vendor.repository.ApprovalActionRepository;
import com.repl.vendor.repository.EmployeeRepository;

import com.repl.vendor.repository.SupplierRepository;
import com.repl.vendor.repository.VendorRequestRepository;
import com.repl.vendor.service.ApprovalService;
import com.repl.vendor.service.MailService;
import com.repl.vendor.util.MailTemplates;
import com.repl.vendor.util.Stamp;

/**
 * Port of the old CategoryHeadServiceImpl (insertCategoryHeadAction, insertSourcingHeadAction,
 * insertHigherAuthAction, insertBudgetControllerAction) and VendorActionDao (the approver lists).
 * The old code repeated the same steps once per level; here they are written once:
 *
 *   Employee sends ─▶ 1 Category Head ─▶ 3 Higher Authority ─▶ 4 Budget Controller (final)
 *                     (2 Sourcing Head, no longer used, also moves on to 3)
 *   DYNAMIC (2026-12-02): a level with no active approver in Login Access (for the request's
 *   category + sub category + requester's plant) is skipped, with a SKIPPED row in the history;
 *   the last level that has an approver is the final one — see ApprovalFlow.
 *
 *   APPROVE  their pending step → 1; earlier rejections of theirs at that level → 3 (superseded);
 *            a pending step is opened for the next level's approver, looked up in Login Access
 *            (vas_user_role_access: role + category + sub category + requester's plant, see
 *            LoginAccessApprovers). No approver set for the next level = refused.
 *            Level 4 is final: request → approved (1), vendor / customer code saved, and a
 *            pts_supplier_mst row added when the supplier type is VENDOR or BOTH.
 *   REJECT   their pending step → 2 and the request → rejected (2): it goes back to the employee,
 *            who corrects it and re-submits it to this same approver.
 *
 * Who may act: the approver the pending step is assigned to (approval_action_autho), holding the
 * level's role in vas_user_role_access. Mail: each step builds the old e-mail ("EMAIL START"
 * below); MailServiceImpl prints it in the console and the real send is commented out.
 */
@Service
@Transactional(readOnly = true)
public class ApprovalServiceImpl implements ApprovalService {

	private static final Logger log = LoggerFactory.getLogger(ApprovalServiceImpl.class);

	private final VendorRequestRepository requests;
	private final ApprovalActionRepository approvals;
	private final LoginAccessApprovers approvers;
	private final EmployeeRepository employees;
	private final LoginAccessRoles access;
	private final SupplierRepository suppliers;
	private final MailService mailService;
	private final AppProperties props;

	public ApprovalServiceImpl(VendorRequestRepository requests, ApprovalActionRepository approvals,
			LoginAccessApprovers approvers, EmployeeRepository employees, LoginAccessRoles access,
			SupplierRepository suppliers, MailService mailService, AppProperties props) {
		this.mailService = mailService;
		this.props = props;
		this.requests = requests;
		this.approvals = approvals;
		this.approvers = approvers;
		this.employees = employees;
		this.access = access;
		this.suppliers = suppliers;
	}

	// ------------------------------------------------------------------------------------------
	// Lists
	// ------------------------------------------------------------------------------------------

	@Override
	public List<VendorRequestSummary> list(long approverCode, int level, Status status) {
		ApprovalLevel.of(level); // rejects an unknown level
		// DTO projections: the list columns only, then the requesters in one more query.
		List<VendorRequestSummary> rows = switch (status) {
			case PENDING, APPROVED -> requests.findSummariesForApprover(approverCode, level, status.code());
			case REJECTED -> requests.findRejectedSummaries(approverCode, level);
			case SUPERSEDED -> throw ApiException.badRequest("Unknown status.");
		};
		var requesters = requestersByCode(rows.stream().map(VendorRequestSummary::requesterCode).toList());
		return rows.stream().map(r -> r.withRequester(requesters.get(r.requesterCode()))).toList();
	}

	// ------------------------------------------------------------------------------------------
	// Approve / reject
	// ------------------------------------------------------------------------------------------

	@Override
	@Transactional
	public String decide(long requestId, DecisionRequest in, Long actor) {
		var level = ApprovalLevel.of(in.level());
		long approver = in.approverCode();
		if (actor != null && actor != approver) {
			throw ApiException.forbidden("You can only act on requests assigned to you.");
		}
		requireRole(approver, level);

		var request = requests.findWithCategoryById(requestId)
				.orElseThrow(() -> ApiException.notFound("Vendor request " + requestId));
		// Nobody approves or rejects a request they raised themselves.
		if (Objects.equals(request.getRequestedBy(), approver)) {
			throw ApiException.forbidden("You cannot approve or reject a request you raised yourself.");
		}
		var step = approvals.findFirstByRequestIdAndApproverCodeAndLevelAndActionOrderByIdDesc(requestId, approver,
				level.code(), Status.PENDING.code())
				.orElseThrow(() -> ApiException.conflict("This request is not pending with you. It may already have been approved or rejected."));
		if (!Objects.equals(request.getStatus(), Status.PENDING.code())) {
			throw ApiException.conflict("This request is no longer pending.");
		}

		// The old screen required a comment for both approve and reject.
		var comment = in.comment() == null ? "" : in.comment().trim();
		if (comment.isEmpty()) {
			throw ApiException.badRequest("Please enter Comment.");
		}
		var stamp = Stamp.now();

		return switch (in.decision()) {
			case APPROVE -> approve(request, step, level, comment, stamp, in);
			case REJECT -> reject(request, step, comment, stamp);
		};
	}

	private String approve(VendorRequest request, ApprovalAction step, ApprovalLevel level, String comment,
			Stamp stamp, DecisionRequest in) {
		// Dynamic flow: the next level that has an approver in Login Access (levels without one are
		// skipped); none left = this approval is the final one. Looked up BEFORE changing anything.
		var route = routeAfter(request, level);
		var next = route.level();

		// Login Access changed after this page was opened: the screen and the current flow disagree
		// on whether this is the final approval (Vendor / Customer Code). Refuse BEFORE changing
		// anything; a reload shows the right form.
		if (in.finalStep() != null && in.finalStep() == next.isPresent()) {
			throw ApiException.conflict(next.isPresent()
					? "The approval flow of this request was changed in Login Access: after you, the request now goes "
							+ "to " + ApprovalFlow.label(next.get()) + ", so you do not enter the Vendor / Customer Code. "
							+ "Please reload the page and approve again."
					: "The approval flow of this request was changed in Login Access: you are now the final approver "
							+ "and must enter the Vendor / Customer Code. Please reload the page and approve again.");
		}

		if (next.isPresent()) {
			var nextApprover = route.approver();
			close(step, Decision.APPROVE, comment, stamp);
			approvals.supersedeRejections(request.getId(), step.getApproverCode(), level.code());
			recordSkips(request.getId(), route, stamp);
			approvals.save(ApprovalAction.pending(request.getId(), nextApprover, next.get().code()));
			log.info("Request {} approved at level {} by {} -> level {} approver {}", request.getId(), level.code(),
					step.getApproverCode(), next.get().code(), nextApprover);

			//EMAIL START — approved, moves on: TO the next approver (it is now pending with them),
			// CC the employee, REPLY-TO the approver who approved. Console print only.
			var requester = employees.findFirstByEmpCode(request.getRequestedBy()).orElse(null);
			var actor = employees.findFirstByEmpCode(step.getApproverCode()).orElse(null);
			var nextEmp = employees.findFirstByEmpCode(nextApprover).orElse(null);
			var rows = MailTemplates.requestRows(request, requester,
					new MailTemplates.Row("Approver's Remark", comment),
					new MailTemplates.Row("Now Pending With", ApprovalFlow.label(next.get()) + " - " + nameOf(nextEmp, nextApprover)));
			String actorName = MailTemplates.personName(actor, step.getApproverCode());
			mailService.send(new MailService.Mail(emailOf(nextEmp), emailOf(requester), emailOf(actor),
					"Vendor Addition Request Approved by Mr./Ms. " + actorName,
					MailTemplates.page(decidedIntro(request, "approved", actorName)
							+ " It is now waiting for your approval.", rows, props.mail().portalLink(), actorName)));
			//EMAIL END
			return "Vendor addition request approved successfully. It has moved to " + ApprovalFlow.label(next.get())
					+ ".";
		}

		// Final level (no later level has an approver in Login Access): the vendor is added.
		var supplierType = request.getSupplierType() == null ? "" : request.getSupplierType().trim();
		var vendorCode = blankToNull(in.vendorCode());
		var customerCode = blankToNull(in.customerCode());
		boolean needsVendorCode = supplierType.equals("VENDOR") || supplierType.equals("BOTH");
		boolean needsCustomerCode = supplierType.equals("CUSTOMER CODE") || supplierType.equals("BOTH");
		if (needsVendorCode && vendorCode == null) {
			throw ApiException.badRequest("Please enter Vendor Code.");
		}
		if (needsCustomerCode && customerCode == null) {
			throw ApiException.badRequest("Please enter Customer Code.");
		}
		if (needsVendorCode) {
			checkVendorCode(request, vendorCode);
		}
		if (needsCustomerCode) {
			checkCustomerCode(request, customerCode);
		}

		close(step, Decision.APPROVE, comment, stamp);
		approvals.supersedeRejections(request.getId(), step.getApproverCode(), level.code());
		recordSkips(request.getId(), route, stamp); // later levels with no approver
		request.setStatus(Status.APPROVED.code());
		request.setExistingStatus(Status.APPROVED.code());
		request.setUpdateVendorDate(stamp.date());
		request.setVendorCode(vendorCode);
		request.setCustomerCode(customerCode);
		requests.save(request);
		if (needsVendorCode) {
			// An approved vendor edited later keeps its supplier row (same vendor code): only the
			// name is updated, so the supplier list gets no duplicate.
			var existing = suppliers.findFirstByVendorCodeOrderByIdDesc(vendorCode);
			if (existing.isPresent()) {
				existing.get().setSupplierName(request.getVendorName());
				suppliers.save(existing.get());
			} else {
				suppliers.save(new Supplier(request.getVendorName(), vendorCode, stamp.date(), stamp.time(),
						step.getApproverCode()));
			}
		}
		log.info("Request {} finally approved by {} (vendor code {}, customer code {})", request.getId(),
				step.getApproverCode(), vendorCode, customerCode);

		//EMAIL START — final approval: TO the employee, REPLY-TO the final approver. Console print only.
		var requester = employees.findFirstByEmpCode(request.getRequestedBy()).orElse(null);
		var actor = employees.findFirstByEmpCode(step.getApproverCode()).orElse(null);
		// Only the codes this supplier type has (VENDOR: vendor code, CUSTOMER CODE: customer code).
		var extra = new java.util.ArrayList<MailTemplates.Row>();
		if (vendorCode != null) {
			extra.add(new MailTemplates.Row("Vendor Code", vendorCode));
		}
		if (customerCode != null) {
			extra.add(new MailTemplates.Row("Customer Code", customerCode));
		}
		extra.add(new MailTemplates.Row("Approver's Remark", comment));
		extra.add(new MailTemplates.Row("Status", "Approved - vendor addition completed"));
		var rows = MailTemplates.requestRows(request, requester, extra.toArray(MailTemplates.Row[]::new));
		String actorName = MailTemplates.personName(actor, step.getApproverCode());
		mailService.send(new MailService.Mail(emailOf(requester), null, emailOf(actor),
				"Vendor Addition Process Completed Successfully",
				MailTemplates.page(decidedIntro(request, "finally approved", actorName)
						+ " The vendor has been added to the system.", rows, props.mail().portalLink(), actorName)));
		//EMAIL END
		return "Vendor addition request approved successfully.";
	}

	/*
	 * Vendor Code / Customer Code on the final approval: numbers only, and not already given to
	 * another vendor. An approved vendor that was edited and is re-approved may keep its own code
	 * (the code already saved on this request).
	 */

	private void checkVendorCode(VendorRequest request, String vendorCode) {
		requireDigits("Vendor Code", vendorCode);
		if (vendorCode.equals(blankToNull(request.getVendorCode()))) {
			return; // its own code from the earlier approval
		}
		var holder = requests.findFirstByVendorCodeAndIdNot(vendorCode, request.getId())
				.map(VendorRequest::getVendorName)
				.or(() -> suppliers.findFirstByVendorCodeOrderByIdDesc(vendorCode).map(Supplier::getSupplierName));
		if (holder.isPresent()) {
			throw duplicateCode("Vendor Code", vendorCode, holder.get());
		}
	}

	private void checkCustomerCode(VendorRequest request, String customerCode) {
		requireDigits("Customer Code", customerCode);
		if (customerCode.equals(blankToNull(request.getCustomerCode()))) {
			return; // its own code from the earlier approval
		}
		var holder = requests.findFirstByCustomerCodeAndIdNot(customerCode, request.getId());
		if (holder.isPresent()) {
			throw duplicateCode("Customer Code", customerCode, holder.get().getVendorName());
		}
	}

	private static void requireDigits(String label, String code) {
		if (!code.matches("\\d+")) {
			throw ApiException.badRequest(label + " must contain numbers only.");
		}
	}

	private static ApiException duplicateCode(String label, String code, String holderName) {
		var name = holderName == null ? "" : holderName.trim();
		return ApiException.conflict(label + " " + code + " is already given to "
				+ (name.isEmpty() ? "another vendor" : name) + ". Please enter a different " + label + ".");
	}

	private String reject(VendorRequest request, ApprovalAction step, String comment, Stamp stamp) {
		close(step, Decision.REJECT, comment, stamp);
		request.setStatus(Status.REJECTED.code());
		requests.save(request);
		// The request now waits in the employee's login to be corrected and re-submitted:
		// a pending row (action 0) for the employee, level 0. On re-submit this same row becomes -1.
		approvals.save(ApprovalAction.pending(request.getId(), request.getRequestedBy(), ApprovalAction.EMPLOYEE_LEVEL));
		log.info("Request {} rejected at level {} by {} -> pending with employee {}", request.getId(), step.getLevel(),
				step.getApproverCode(), request.getRequestedBy());

		//EMAIL START — rejected: TO the employee (it is now pending with them to correct and
		// re-submit), REPLY-TO the approver who rejected. Console print only.
		var requester = employees.findFirstByEmpCode(request.getRequestedBy()).orElse(null);
		var actor = employees.findFirstByEmpCode(step.getApproverCode()).orElse(null);
		var rows = MailTemplates.requestRows(request, requester,
				new MailTemplates.Row("Approver's Remark", comment),
				new MailTemplates.Row("Now Pending With", "Employee - " + nameOf(requester, request.getRequestedBy())
						+ ", to correct and re-submit"));
		String actorName = MailTemplates.personName(actor, step.getApproverCode());
		mailService.send(new MailService.Mail(emailOf(requester), null, emailOf(actor),
				"Vendor Addition Request Rejected by Mr./Ms. " + actorName,
				MailTemplates.page(decidedIntro(request, "rejected", actorName)
						+ " Please correct it as per the remark and re-submit it.", rows, props.mail().portalLink(),
						actorName)));
		//EMAIL END
		return "Vendor addition request rejected successfully.";
	}

	// ------------------------------------------------------------------------------------------
	// Helpers
	// ------------------------------------------------------------------------------------------

	private void close(ApprovalAction step, Decision decision, String comment, Stamp stamp) {
		step.setAction(decision.status().code());
		step.setComment(comment == null || comment.isEmpty() ? null : comment);
		step.setActionDate(stamp.date());
		step.setActionTime(stamp.time());
		approvals.save(step);
	}

	/** The person must hold the level's role (active) in vas_user_role_access. */
	private void requireRole(long empCode, ApprovalLevel level) {
		var roleName = level.role().dbName();
		boolean has = access.activeRoleNames(empCode).stream()
				.filter(Objects::nonNull)
				.anyMatch(r -> r.trim().equalsIgnoreCase(roleName));
		if (!has) {
			throw ApiException.forbidden("You do not have the " + roleName + " role. Please contact the administrator.");
		}
	}

	/** Where the request goes after this level, from Login Access (see LoginAccessApprovers). */
	private LoginAccessApprovers.Route routeAfter(VendorRequest request, ApprovalLevel level) {
		var category = request.getCategory();
		var sub = request.getSubCategory();
		return approvers.route(request.getRequestedBy(), request.getCategoryId(),
				category == null ? "" : category.getName(), request.getSubCategoryId(),
				sub == null ? "" : sub.getName(), level.code());
	}

	/**
	 * Skipped levels are NOT written to the Approval History (user's decision, 2026-12-02): the
	 * request simply goes straight to the next approver. Only logged.
	 */
	private void recordSkips(long requestId, LoginAccessApprovers.Route route, Stamp stamp) {
		route.skipped().forEach(s -> log.info("Request {}: {}", requestId, s.reason()));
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

	// --- mail helpers ---

	private static String emailOf(Employee e) {
		return e == null ? null : e.getEmail();
	}

	/** "First Last (code)"; just the code when the employee is not found. */
	private static String nameOf(Employee e, Long code) {
		return e == null ? "Employee " + code : e.fullName() + " (" + code + ")";
	}

	/** "The vendor addition request for the supplier X has been approved by Y." */
	private static String decidedIntro(VendorRequest r, String verb, String actorName) {
		return "The vendor addition request for the supplier <b>" + MailTemplates.esc(r.getVendorName())
				+ "</b> has been " + verb + " by " + MailTemplates.esc(actorName) + ".";
	}
}
