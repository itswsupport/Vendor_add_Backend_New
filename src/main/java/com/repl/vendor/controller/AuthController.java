package com.repl.vendor.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.repl.vendor.dto.request.LoginRequest;
import com.repl.vendor.dto.response.ApiResponse;
import com.repl.vendor.dto.response.LoginResponse;
import com.repl.vendor.service.AuthService;

import jakarta.validation.Valid;

/**
 * POST /auth/login   { "empCode": 101099, "password": "..." }  -> employee + roles
 * POST /auth/logout  stateless; nothing is kept on the server, so this only acknowledges.
 * GET  /auth/session keep-alive while the user is active (renews the 30-minute session).
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

	private final AuthService service;

	public AuthController(AuthService service) {
		this.service = service;
	}

	@PostMapping("/login")
	public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
		return ApiResponse.ok("Login successful.", service.login(request));
	}

	@PostMapping("/logout")
	public ResponseEntity<ApiResponse<Void>> logout() {
		return ApiResponse.ok("Logged out.", null);
	}

	/**
	 * Keep-alive: the screen calls this while the user is active but not loading data. The token
	 * check and the renewed token (X-Auth-Token) are done by AuthInterceptor, so nothing else is needed.
	 */
	@GetMapping("/session")
	public ResponseEntity<ApiResponse<Void>> session() {
		return ApiResponse.ok("Session active.", null);
	}
}