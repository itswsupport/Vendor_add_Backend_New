package com.repl.vendor.service.impl;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.repl.vendor.constant.Status;
import com.repl.vendor.model.LoginAccess;
import com.repl.vendor.model.Role;
import com.repl.vendor.repository.LoginAccessRepository;
import com.repl.vendor.repository.RoleRepository;

/**
 * The roles in Login Access rows. vas_user_role_access.role_id holds a comma list of
 * vas_role_master ids ("1,7"); this turns them into roles. Only ACTIVE rows on ACTIVE roles count.
 * An id that is no longer in vas_role_master is ignored.
 */
@Component
public class LoginAccessRoles {

	private final LoginAccessRepository access;
	private final RoleRepository roles;

	public LoginAccessRoles(LoginAccessRepository access, RoleRepository roles) {
		this.access = access;
		this.roles = roles;
	}

	/** Every role by id (Active and Inactive). */
	public Map<Long, Role> roleById() {
		return roles.findAll().stream().collect(Collectors.toMap(Role::getId, Function.identity(), (x, y) -> x));
	}

	/** The names of the Active roles in this row (Active role master entries only). */
	public static List<String> activeNames(LoginAccess a, Map<Long, Role> roleById) {
		return a.getRoleIds().stream()
				.map(roleById::get)
				.filter(r -> r != null && r.getName() != null && !Objects.equals(r.getStatus(), Status.INACTIVE))
				.map(r -> r.getName().trim())
				.distinct()
				.toList();
	}

	/** One employee's Active rows (oldest first). */
	public List<LoginAccess> activeRowsOf(long empCode) {
		return access.findByEmpCodeOrderByIdAsc(empCode).stream()
				.filter(a -> !Objects.equals(a.getStatus(), Status.INACTIVE))
				.toList();
	}

	/** The names of the Active roles one employee holds — read at login. */
	public List<String> activeRoleNames(long empCode) {
		var byId = roleById();
		return activeRowsOf(empCode).stream()
				.flatMap(a -> activeNames(a, byId).stream())
				.distinct()
				.toList();
	}

	/** The Active rows holding this (Active) role, by vas_role_master name, oldest first. */
	public List<LoginAccess> activeRowsWithRole(String roleName) {
		var ids = roles.findAll().stream()
				.filter(r -> r.getName() != null && r.getName().trim().equalsIgnoreCase(roleName.trim()))
				.filter(r -> !Objects.equals(r.getStatus(), Status.INACTIVE))
				.map(Role::getId)
				.collect(Collectors.toSet());
		if (ids.isEmpty()) {
			return List.of();
		}
		return access.findActive(Status.INACTIVE).stream()
				.filter(a -> containsAny(a.getRoleIds(), ids))
				.toList();
	}

	static boolean containsAny(Collection<Long> have, Collection<Long> wanted) {
		return have.stream().anyMatch(wanted::contains);
	}
}
