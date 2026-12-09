package com.repl.vendor.security;

import java.util.Set;

import com.repl.vendor.constant.BuiltInRole;

/**
 * The signed-in employee, read from the login token on every request (see AuthInterceptor).
 * Controllers receive it as a method parameter: {@code AuthUser user}.
 *
 * @param empCode the employee's code (emp_details_mst.emp_code)
 * @param roles   the VAS role names they held at login (vas_role_master.role)
 * @param loginAt when they logged in (epoch seconds) — kept when the token is renewed, so the
 *                session cannot be stretched past app.auth.max-session-hours
 */
public record AuthUser(long empCode, Set<String> roles, long loginAt) {

	public boolean hasRole(BuiltInRole role) {
		return roles.stream().anyMatch(r -> r.equalsIgnoreCase(role.dbName()));
	}

	public boolean isAdmin() {
		return hasRole(BuiltInRole.ADMIN);
	}

	/**
	 * Holds a role other than EMPLOYEE and VENDOR-REPORT (approvers, admin, MD …) — may open any
	 * request, as before. VENDOR-REPORT alone does not count: that holder sees only its own scope.
	 */
	public boolean hasStaffRole() {
		return roles.stream().anyMatch(r -> !r.equalsIgnoreCase(BuiltInRole.EMPLOYEE.dbName())
				&& !BuiltInRole.VENDOR_REPORT.matches(r));
	}

	/**
	 * Opens Vendor Reports: ONLY the REPORT-VIEWER role (scope: ReportAccess). ADMIN / MD / JMD no
	 * longer get it by default — they need REPORT-VIEWER ticked in Login Access too.
	 */
	public boolean isReportViewer() {
		return roles.stream().anyMatch(BuiltInRole.VENDOR_REPORT::matches);
	}

	/** Holds the role of any approval level (Approver-1/2/3 or Sourcing Head). */
	public boolean isApprover() {
		return hasRole(BuiltInRole.CATEGORY_HEAD) || hasRole(BuiltInRole.SOURCING_HEAD)
				|| hasRole(BuiltInRole.HIGHER_AUTHORITY) || hasRole(BuiltInRole.BUDGET_CONTROLLER);
	}
}
