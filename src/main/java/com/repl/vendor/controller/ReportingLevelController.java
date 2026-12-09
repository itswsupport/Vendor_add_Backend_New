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

import com.repl.vendor.dto.request.ReportingLevelRequest;
import com.repl.vendor.dto.response.ApiResponse;
import com.repl.vendor.dto.response.LevelResponse;
import com.repl.vendor.dto.response.ReportingLevelResponse;
import com.repl.vendor.service.ReportingLevelService;
import com.repl.vendor.security.AuthUser;

import jakarta.validation.Valid;

/**
 * GET  /reporting-levels          who approves at which level
 * GET  /reporting-levels/levels   the level list (vas_level_mst)
 * POST /reporting-levels, PUT /reporting-levels/{id}
 */
@RestController
@RequestMapping("/reporting-levels")
public class ReportingLevelController {

	private final ReportingLevelService service;

	public ReportingLevelController(ReportingLevelService service) {
		this.service = service;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<ReportingLevelResponse>>> list() {
		return ApiResponse.ok(service.list());
	}

	@GetMapping("/levels")
	public ResponseEntity<ApiResponse<List<LevelResponse>>> levels() {
		return ApiResponse.ok(service.levels());
	}

	@PostMapping
	public ResponseEntity<ApiResponse<ReportingLevelResponse>> create(@Valid @RequestBody ReportingLevelRequest request,
			AuthUser user) {
		return ApiResponse.created("Reporting level added successfully.", service.create(request, user.empCode()));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<ReportingLevelResponse>> update(@PathVariable long id,
			@Valid @RequestBody ReportingLevelRequest request) {
		return ApiResponse.ok("Reporting level updated successfully.", service.update(id, request));
	}
}