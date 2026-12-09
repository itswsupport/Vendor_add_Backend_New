package com.repl.vendor.service.impl;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.response.EmployeeDetail;
import com.repl.vendor.dto.response.EmployeeSummary;
import com.repl.vendor.exception.ApiException;
import com.repl.vendor.model.Employee;
import com.repl.vendor.repository.EmployeeRepository;
import com.repl.vendor.service.EmployeeService;

@Service
@Transactional(readOnly = true)
public class EmployeeServiceImpl implements EmployeeService {

	private final EmployeeRepository repository;

	public EmployeeServiceImpl(EmployeeRepository repository) {
		this.repository = repository;
	}

	@Override
	public List<EmployeeSummary> activeEmployees() {
		// DTO projection: emp code + name only, straight from the database.
		return repository.findActiveSummaries(Status.ACTIVE).stream()
				.filter(e -> e.empCode() != null)
				.toList();
	}

	@Override
	public EmployeeDetail details(long empCode) {
		return find(empCode).map(EmployeeDetail::of)
				.orElseThrow(() -> ApiException.notFound("Employee " + empCode));
	}

	@Override
	public Optional<Employee> find(long empCode) {
		return repository.findFirstByEmpCode(empCode);
	}

	@Override
	public Map<Long, Employee> byCodes(Collection<Long> empCodes) {
		var codes = empCodes.stream().filter(Objects::nonNull).collect(Collectors.toSet());
		if (codes.isEmpty()) {
			return Map.of();
		}
		return repository.findByEmpCodeIn(codes).stream()
				.collect(Collectors.toMap(Employee::getEmpCode, Function.identity(), (a, b) -> a));
	}
}
