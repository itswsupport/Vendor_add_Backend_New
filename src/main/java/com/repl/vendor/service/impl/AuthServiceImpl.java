package com.repl.vendor.service.impl;

import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.repl.vendor.config.AppProperties;
import com.repl.vendor.constant.BuiltInRole;
import com.repl.vendor.dto.request.LoginRequest;
import com.repl.vendor.dto.response.EmployeeDetail;
import com.repl.vendor.dto.response.LoginResponse;
import com.repl.vendor.exception.ApiException;
import com.repl.vendor.repository.EmployeeRepository;
import com.repl.vendor.security.TokenService;
import com.repl.vendor.service.AuthService;

@Service
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {

	private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);
	private static final String BAD_LOGIN = "Invalid employee code or password.";

	private final EmployeeRepository employees;
	private final LoginAccessRoles access;
	private final AppProperties props;
	private final TokenService tokens;
	private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

	public AuthServiceImpl(EmployeeRepository employees, LoginAccessRoles access, AppProperties props,
			TokenService tokens) {
		this.employees = employees;
		this.access = access;
		this.props = props;
		this.tokens = tokens;
	}

	@Override
	public LoginResponse login(LoginRequest request) {
		var employee = employees.findFirstByEmpCode(request.empCode())
				.orElseThrow(() -> ApiException.unauthorized("User not found."));

		if (props.login().passwordVerify()) {
			var hash = employee.getPassword();
			if (request.password() == null || hash == null || !matches(request.password(), hash)) {
				throw ApiException.unauthorized(BAD_LOGIN);
			}
		} else {
			log.warn("app.login.password-verify=false: password NOT checked for {}", request.empCode());
		}

		// Active access rows on active roles only. Only the role NAMES are read (not the plant /
		// category lists), so nothing in those columns can ever stop someone signing in.
		List<String> roles;
		try {
			roles = access.activeRoleNames(employee.getEmpCode()).stream()
					.filter(Objects::nonNull)
					.map(String::trim)
					.distinct()
					.toList();
		} catch (DataAccessException e) {
			log.error("Could not read the login access of {}", request.empCode(), e);
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
					"Your access could not be read right now. Please try again, or contact the administrator.");
		}

		// Every employee in emp_details_mst may sign in. Someone with no VAS role assigned
		// signs in as a plain EMPLOYEE (they can raise vendor requests).
		if (roles.isEmpty()) {
			roles = List.of(BuiltInRole.EMPLOYEE.dbName());
		}
		return new LoginResponse(EmployeeDetail.of(employee), roles, tokens.issue(employee.getEmpCode(), roles));
	}

	private boolean matches(String raw, String hash) {
		try {
			return encoder.matches(raw, hash);
		} catch (IllegalArgumentException notBcrypt) {
			return false;
		}
	}
}
