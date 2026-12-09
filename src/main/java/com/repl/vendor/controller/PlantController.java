package com.repl.vendor.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.repl.vendor.dto.response.ApiResponse;
import com.repl.vendor.dto.response.PlantResponse;
import com.repl.vendor.service.PlantService;

/**
 * GET /plants                 every active plant (db_all_master.plant_mst), with its company
 * GET /plants?companyId=1     the plants of one company
 */
@RestController
@RequestMapping("/plants")
public class PlantController {

	private final PlantService service;

	public PlantController(PlantService service) {
		this.service = service;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<PlantResponse>>> list(@RequestParam(required = false) Long companyId) {
		return ApiResponse.ok(service.plants(companyId));
	}
}