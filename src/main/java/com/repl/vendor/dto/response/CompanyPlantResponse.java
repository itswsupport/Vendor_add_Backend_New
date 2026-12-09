package com.repl.vendor.dto.response;

/** One active row of db_all_master.company_mst — a plant of a company. */
public record CompanyPlantResponse(Long id, String companyName, String companyShortName, String plantCode,
		String plantName) {
}
