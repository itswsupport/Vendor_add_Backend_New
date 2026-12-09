package com.repl.vendor.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.repl.vendor.dto.response.ApiResponse;
import com.repl.vendor.dto.response.CompanyPlantResponse;
import com.repl.vendor.service.CompanyService;

/** GET /companies — every active company / plant row (read only). */
@RestController
@RequestMapping("/companies")
public class CompanyController {

	private final CompanyService service;

	public CompanyController(CompanyService service) {
		this.service = service;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<CompanyPlantResponse>>> list() {
		return ApiResponse.ok(service.companyPlants());
	}
}