package com.repl.vendor.constant;

import java.util.Arrays;

/**
 * Roles the application routes on BY NAME (the frontend picks the dashboard from them).
 * Each name must be exactly what db_ems.vas_role_master.role holds — rename one there and it
 * must be renamed here and in the frontend's src/lib/permissions.js (ROLES) too.
 *
 *   id 3  APPROVER-1  level 1 (was CATEGOEY-HEAD)
 *   id 5  APPROVER-2  level 3 (was HIGHER-AUTHORITY)
 *   id 6  APPROVER-3  level 4, final (was BUDGET-CONTROLLER)
 *
 *   Vendor Reports is opened ONLY by REPORT-VIEWER, limited to the plants / categories /
 *   sub categories of its Login Access row (ADMIN / MD / JMD need REPORT-VIEWER too).
 */
public enum BuiltInRole {
	ADMIN("ADMIN"),
	EMPLOYEE("EMPLOYEE"),
	MD("MD"),
	JMD("JMD"),
	CATEGORY_HEAD("APPROVER-1"),
	SOURCING_HEAD("SOURCING-HEAD"),
	HIGHER_AUTHORITY("APPROVER-2"),
	BUDGET_CONTROLLER("APPROVER-3"),
	VENDOR_REPORT("REPORT-VIEWER"); // role id 12 (was VENDOR-REPORT)

	private final String dbName;

	BuiltInRole(String dbName) {
		this.dbName = dbName;
	}

	public String dbName() {
		return dbName;
	}

	/**
	 * Lenient match: case, spaces, '-' and '_' are ignored, so a role saved in Role Master as
	 * "REPORT VIEWER" or "report_viewer" still counts as REPORT-VIEWER. Used only for the Vendor
	 * Reports checks, so the existing role routing keeps its exact-name matching.
	 */
	public boolean matches(String roleName) {
		return roleName != null && key(roleName).equals(key(dbName));
	}

	private static String key(String s) {
		return s.trim().toUpperCase(java.util.Locale.ROOT).replaceAll("[\\s_-]+", "");
	}

	public static boolean isBuiltIn(String roleName) {
		return roleName != null && Arrays.stream(values()).anyMatch(r -> r.dbName.equalsIgnoreCase(roleName.trim()));
	}
}
