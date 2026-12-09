package com.repl.vendor.dto.response;

import java.util.List;

/**
 * One login access row with names for every id. Companies, plants, roles, categories and sub
 * categories are lists (the row stores them comma-separated). Rows created before 2026-11-18 have
 * no company / plants / categories / sub categories (null / empty lists).
 *
 *   roleIds / roleNames  every role in the row ("1,7" -> [1, 7] / ["ADMIN", "JMD"])
 *   roleId / roleName    kept for older callers: the first id, and all names joined ("ADMIN, JMD")
 */
public record LoginAccessResponse(Long id, Long empCode, String employeeName, List<Long> companyIds,
		List<String> companyNames,
		List<Long> plantIds, List<String> plantCodes, Long roleId, String roleName, List<Long> roleIds,
		List<String> roleNames, List<Long> categoryIds,
		List<String> categoryNames, List<Long> subCategoryIds, List<String> subCategoryNames, Integer status) {
}
