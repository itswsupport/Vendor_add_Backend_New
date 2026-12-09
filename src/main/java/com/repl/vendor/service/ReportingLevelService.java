package com.repl.vendor.service;

import java.util.List;

import com.repl.vendor.dto.request.ReportingLevelRequest;
import com.repl.vendor.dto.response.LevelResponse;
import com.repl.vendor.dto.response.ReportingLevelResponse;

/** Who approves at which level (vas_reporting_level_mst) and the level list (vas_level_mst). */
public interface ReportingLevelService {

	List<ReportingLevelResponse> list();

	List<LevelResponse> levels();

	ReportingLevelResponse create(ReportingLevelRequest request, Long actor);

	ReportingLevelResponse update(long id, ReportingLevelRequest request);
}