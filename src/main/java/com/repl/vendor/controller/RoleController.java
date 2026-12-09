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

import com.repl.vendor.dto.request.RoleRequest;
import com.repl.vendor.dto.response.ApiResponse;
import com.repl.vendor.dto.response.RoleResponse;
import com.repl.vendor.service.RoleService;

import jakarta.validation.Valid;

/** GET /roles, POST /roles, PUT /roles/{id} */
@RestController
@RequestMapping("/roles")
public class RoleController {

	private final RoleService service;

	public RoleController(RoleService service) {
		this.service = service;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<RoleResponse>>> list() {
		return ApiResponse.ok(service.list());
	}

	@PostMapping
	public ResponseEntity<ApiResponse<RoleResponse>> create(@Valid @RequestBody RoleRequest request) {
		return ApiResponse.created("Role added successfully.", service.create(request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<RoleResponse>> update(@PathVariable long id, @Valid @RequestBody RoleRequest request) {
		return ApiResponse.ok("Role updated successfully.", service.update(id, request));
	}
}