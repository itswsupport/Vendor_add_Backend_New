package com.repl.vendor.service.impl;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import com.repl.vendor.dto.response.CompanyPlantResponse;
import com.repl.vendor.service.CompanyService;

/**
 * Reads db_all_master.company_mst with plain SQL (Spring's JdbcClient) rather than a JPA
 * entity: the table belongs to other applications and must never be touched by Hibernate.
 * Only name / plant columns are read — the bank details in that table are not.
 */
@Service
public class CompanyServiceImpl implements CompanyService {

	private static final String SQL = """
			SELECT id, company_name, company_short_name, plant_code, plant_name
			FROM db_all_master.company_mst
			WHERE status = 1
			ORDER BY company_name, plant_code
			""";

	private final JdbcClient jdbc;

	public CompanyServiceImpl(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public List<CompanyPlantResponse> companyPlants() {
		return jdbc.sql(SQL)
				.query((rs, i) -> new CompanyPlantResponse(rs.getLong("id"), trim(rs.getString("company_name")),
						trim(rs.getString("company_short_name")), trim(rs.getString("plant_code")),
						trim(rs.getString("plant_name"))))
				.list();
	}

	private static String trim(String s) {
		return s == null ? null : s.trim();
	}
}
