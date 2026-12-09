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

import com.repl.vendor.dto.request.CategoryRequest;
import com.repl.vendor.dto.response.ApiResponse;
import com.repl.vendor.dto.response.CategoryResponse;
import com.repl.vendor.dto.response.SubCategoryResponse;
import com.repl.vendor.service.CategoryService;
import com.repl.vendor.service.SubCategoryService;
import com.repl.vendor.security.AuthUser;

import jakarta.validation.Valid;

/**
 * GET  /categories                       list
 * GET  /categories/{id}/sub-categories   sub categories of one category
 * POST /categories                       add
 * PUT  /categories/{id}                  edit
 */
@RestController
@RequestMapping("/categories")
public class CategoryController {

	private final CategoryService service;
	private final SubCategoryService subCategories;

	public CategoryController(CategoryService service, SubCategoryService subCategories) {
		this.service = service;
		this.subCategories = subCategories;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<CategoryResponse>>> list() {
		return ApiResponse.ok(service.list());
	}

	@GetMapping("/{id}/sub-categories")
	public ResponseEntity<ApiResponse<List<SubCategoryResponse>>> subCategories(@PathVariable long id) {
		return ApiResponse.ok(subCategories.byCategory(id));
	}

	@PostMapping
	public ResponseEntity<ApiResponse<CategoryResponse>> create(@Valid @RequestBody CategoryRequest request,
			AuthUser user) {
		return ApiResponse.created("Category added successfully.", service.create(request, user.empCode()));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<CategoryResponse>> update(@PathVariable long id,
			@Valid @RequestBody CategoryRequest request) {
		return ApiResponse.ok("Category updated successfully.", service.update(id, request));
	}
}