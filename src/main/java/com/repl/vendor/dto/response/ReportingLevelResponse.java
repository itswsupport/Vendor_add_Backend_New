package com.repl.vendor.dto.response;

import com.repl.vendor.model.Employee;
import com.repl.vendor.model.ReportingLevel;

public record ReportingLevelResponse(Long id, Long authorityEmpCode, String authorityName, Integer level,
		String categoryName, String description, Integer status) {

	public static ReportingLevelResponse of(ReportingLevel r, Employee authority) {
		return new ReportingLevelResponse(r.getId(), r.getAuthorityEmpCode(),
				authority == null ? null : authority.fullName(), r.getLevel(),
				r.getCategoryName() == null ? null : r.getCategoryName().trim(), r.getDescription(), r.getStatus());
	}
}
