package com.repl.vendor.service;

import java.util.List;

import com.repl.vendor.dto.response.PlantResponse;

/** Plants from db_all_master.plant_mst. Read only. */
public interface PlantService {

	/** Active plants; companyId null = every company. */
	List<PlantResponse> plants(Long companyId);
}