package com.repl.vendor.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.repl.vendor.dto.response.EmployeeDetail;
import com.repl.vendor.dto.response.EmployeeSummary;
import com.repl.vendor.model.Employee;

/** Read-only access to the shared employee master. */
public interface EmployeeService {

	List<EmployeeSummary> activeEmployees();

	EmployeeDetail details(long empCode);

	Optional<Employee> find(long empCode);

	/** Employees by code, to put names into lists without one query per row. */
	Map<Long, Employee> byCodes(Collection<Long> empCodes);
}