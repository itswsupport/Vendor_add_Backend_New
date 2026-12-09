package com.repl.vendor.dto.response;

/** One active plant of db_all_master.plant_mst, with the company it belongs to. */
public record PlantResponse(Long plantId, String plantCode, String plantName, Long companyId, String companyName,
		String state, String city) {
}