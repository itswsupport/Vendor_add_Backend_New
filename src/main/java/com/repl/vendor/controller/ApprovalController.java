package com.repl.vendor.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.repl.vendor.constant.ApprovalLevel;
import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.request.DecisionRequest;
import com.repl.vendor.dto.response.ApiResponse;
import com.repl.vendor.dto.response.VendorRequestSummary;
import com.repl.vendor.exception.ApiException;
import com.repl.vendor.security.AuthUser;
import com.repl.vendor.service.ApprovalService;

import jakarta.validation.Valid;

/**
 * The approvers' screens (old CategoryHeadController), for every level:
 * 1 Category Head, 2 Sourcing Head, 3 Higher Authority, 4 Budget Controller.
 *
 *   GET  /approvals?approverCode=&level=&status=   my list      (old GET  categoryHead/pending/list,
 *                                                                          categoryHead/reject/list)
 *   POST /approvals/{requestId}                     approve / reject (old POST categoryHead/save,
 *                                                       sourcingHead/save, higherAuth/save, budgetController/save)
 *
 * status accepts 0/1/2 or pending/approved/rejected.
 * POST body: { approverCode, level, decision: "APPROVE"|"REJECT", comment, vendorCode, customerCode }
 */
@RestController
@RequestMapping("/approvals")
public class ApprovalController {

	private final ApprovalService service;

	public ApprovalController(ApprovalService service) {
		this.service = service;
	}

	/** Only the signed-in approver's own lists, and only at a level whose role they hold. */
	@GetMapping
	public ResponseEntity<ApiResponse<List<VendorRequestSummary>>> list(@RequestParam long approverCode,
			@RequestParam int level, @RequestParam String status, AuthUser user) {
		if (approverCode != user.empCode()) {
			throw ApiException.forbidden("You can only see your own approval lists.");
		}
		var role = ApprovalLevel.of(level).role();
		if (!user.hasRole(role)) {
			throw ApiException.forbidden("You do not have the " + role.dbName() + " role.");
		}
		return ApiResponse.ok(service.list(approverCode, level, Status.parse(status)));
	}

	/** The acting approver is the signed-in employee (from the token), never a value the browser sends. */
	@PostMapping("/{requestId}")
	public ResponseEntity<ApiResponse<Void>> decide(@PathVariable long requestId,
			@Valid @RequestBody DecisionRequest request, AuthUser user) {
		return ApiResponse.ok(service.decide(requestId, request, user.empCode()), null);
	}
}
