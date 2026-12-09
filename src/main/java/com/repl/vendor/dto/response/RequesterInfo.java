package com.repl.vendor.dto.response;

import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The requester columns a request list shows, read straight from the database by a DTO projection
 * (EmployeeRepository.findRequesters): no full Employee entity, no password hash, one query for all rows.
 */
public record RequesterInfo(Long empCode, String fullName, String plantCode, String departmentName) {

	/** Used by the JPQL "select new": builds "First Last" as Employee.fullName() does. */
	public RequesterInfo(Long empCode, String firstName, String lastName, String plantCode, String departmentName) {
		this(empCode, join(firstName, lastName), plantCode, departmentName);
	}

	private static String join(String... parts) {
		return Stream.of(parts).filter(Objects::nonNull).map(String::trim)
				.filter(s -> !s.isEmpty()).collect(Collectors.joining(" "));
	}
}
