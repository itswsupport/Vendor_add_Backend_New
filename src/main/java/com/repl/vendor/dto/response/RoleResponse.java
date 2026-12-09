package com.repl.vendor.dto.response;

import com.repl.vendor.constant.BuiltInRole;
import com.repl.vendor.model.Role;

/** builtIn = the frontend routes on this name, so it cannot be renamed. */
public record RoleResponse(Long id, String name, String description, Integer status, boolean builtIn) {

	public static RoleResponse of(Role r) {
		return new RoleResponse(r.getId(), r.getName(), r.getDescription(), r.getStatus(),
				BuiltInRole.isBuiltIn(r.getName()));
	}
}
