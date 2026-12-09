package com.repl.vendor.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.repl.vendor.dto.response.ApiResponse;
import com.repl.vendor.dto.response.EmployeeDetail;
import com.repl.vendor.dto.response.EmployeeSummary;
import com.repl.vendor.service.EmployeeService;

/**
 * GET /employees            active employees (code + name)
 * GET /employees/{empCode}  one employee with department, designation and plant
 */
@RestController
@RequestMapping("/employees")
public class EmployeeController {

	private final EmployeeService service;

	public EmployeeController(EmployeeService service) {
		this.service = service;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<EmployeeSummary>>> list() {
		return ApiResponse.ok(service.activeEmployees());
	}

	@GetMapping("/{empCode}")
	public ResponseEntity<ApiResponse<EmployeeDetail>> details(@PathVariable long empCode) {
		return ApiResponse.ok(service.details(empCode));
	}
}