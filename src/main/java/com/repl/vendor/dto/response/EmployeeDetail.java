package com.repl.vendor.dto.response;

import com.repl.vendor.model.Employee;

/** One employee with department, designation and plant. Never carries the password. */
public record EmployeeDetail(Long empCode, String firstName, String middleName, String lastName, String fullName,
		String email, String mobile, Ref department, Ref designation, PlantRef plant) {

	public static EmployeeDetail of(Employee e) {
		if (e == null) {
			return null;
		}
		var d = e.getDepartment();
		var g = e.getDesignation();
		return new EmployeeDetail(e.getEmpCode(), e.getFirstName(), e.getMiddleName(), e.getLastName(), e.fullName(),
				e.getEmail(), e.getMobile(),
				d == null ? null : new Ref(d.getId(), d.getName()),
				g == null ? null : new Ref(g.getId(), g.getName()),
				PlantRef.of(e.getPlant()));
	}
}
