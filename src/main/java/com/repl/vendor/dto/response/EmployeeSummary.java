package com.repl.vendor.dto.response;

import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** One row of the employee dropdown. */
public record EmployeeSummary(Long empCode, String fullName) {

	/**
	 * DTO projection used by EmployeeRepository.findActiveSummaries ("select new"): only the code and
	 * the two name columns are read, not the whole employee row. Builds "First Last" as Employee.fullName().
	 */
	public EmployeeSummary(Long empCode, String firstName, String lastName) {
		this(empCode, Stream.of(firstName, lastName).filter(Objects::nonNull).map(String::trim)
				.filter(s -> !s.isEmpty()).collect(Collectors.joining(" ")));
	}
}
