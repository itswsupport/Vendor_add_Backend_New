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

import com.repl.vendor.dto.request.SubCategoryRequest;
import com.repl.vendor.dto.response.ApiResponse;
import com.repl.vendor.dto.response.SubCategoryResponse;
import com.repl.vendor.service.SubCategoryService;
import com.repl.vendor.security.AuthUser;

import jakarta.validation.Valid;

/** GET /sub-categories, POST /sub-categories, PUT /sub-categories/{id} */
@RestController
@RequestMapping("/sub-categories")
public class SubCategoryController {

	private final SubCategoryService service;

	public SubCategoryController(SubCategoryService service) {
		this.service = service;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<SubCategoryResponse>>> list() {
		return ApiResponse.ok(service.list());
	}

	@PostMapping
	public ResponseEntity<ApiResponse<SubCategoryResponse>> create(@Valid @RequestBody SubCategoryRequest request,
			AuthUser user) {
		return ApiResponse.created("Sub category added successfully.", service.create(request, user.empCode()));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<SubCategoryResponse>> update(@PathVariable long id,
			@Valid @RequestBody SubCategoryRequest request) {
		return ApiResponse.ok("Sub category updated successfully.", service.update(id, request));
	}
}