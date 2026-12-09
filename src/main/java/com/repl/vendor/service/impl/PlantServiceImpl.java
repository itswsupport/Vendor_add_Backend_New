package com.repl.vendor.service.impl;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import com.repl.vendor.dto.response.PlantResponse;
import com.repl.vendor.service.PlantService;

/**
 * Reads db_all_master.plant_mst with plain SQL (JdbcClient), like the company list: the table
 * belongs to other applications and Hibernate must never touch it. Only the columns the screen
 * needs are read.
 */
@Service
public class PlantServiceImpl implements PlantService {

	private static final String SQL = """
			SELECT plant_id, plant_code, plant_name, company_id, company_name, plant_state, plant_city
			FROM db_all_master.plant_mst
			WHERE status = 1 AND (:companyId IS NULL OR company_id = :companyId)
			ORDER BY company_id, plant_code
			""";

	private final JdbcClient jdbc;

	public PlantServiceImpl(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public List<PlantResponse> plants(Long companyId) {
		return jdbc.sql(SQL)
				.param("companyId", companyId)
				.query((rs, i) -> new PlantResponse(
						rs.getLong("plant_id"),
						trim(rs.getString("plant_code")),
						trim(rs.getString("plant_name")),
						(Long) rs.getObject("company_id", Long.class),
						trim(rs.getString("company_name")),
						trim(rs.getString("plant_state")),
						trim(rs.getString("plant_city"))))
				.list();
	}

	private static String trim(String s) {
		return s == null ? null : s.trim();
	}
}