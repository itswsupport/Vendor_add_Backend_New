package com.repl.vendor.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.repl.vendor.dto.request.LoginAccessRequest;
import com.repl.vendor.dto.response.ApiResponse;
import com.repl.vendor.dto.response.LoginAccessResponse;
import com.repl.vendor.service.LoginAccessService;
import com.repl.vendor.security.AuthUser;

import jakarta.validation.Valid;

/**
 * GET  /login-access        every row (one per employee + role)
 * POST /login-access        add   — plants / categories / sub categories saved comma-separated in ONE row
 * PUT  /login-access/{id}   edit
 */
@RestController
@RequestMapping("/login-access")
public class LoginAccessController {

	private final LoginAccessService service;

	public LoginAccessController(LoginAccessService service) {
		this.service = service;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<LoginAccessResponse>>> list() {
		return ApiResponse.ok(service.list());
	}

	@PostMapping
	public ResponseEntity<ApiResponse<LoginAccessResponse>> create(@Valid @RequestBody LoginAccessRequest request,
			AuthUser user) {
		return ApiResponse.created("Login access added successfully.", service.create(request, user.empCode()));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<LoginAccessResponse>> update(@PathVariable long id,
			@Valid @RequestBody LoginAccessRequest request) {
		return ApiResponse.ok("Login access updated successfully.", service.update(id, request));
	}
}
