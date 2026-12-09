package com.repl.vendor.service;

import java.util.List;

import com.repl.vendor.dto.response.CompanyPlantResponse;

/** Companies and their plants from db_all_master.company_mst. Read only. */
public interface CompanyService {

	List<CompanyPlantResponse> companyPlants();
}