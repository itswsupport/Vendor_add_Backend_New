package com.repl.vendor.service;

import java.util.List;

import com.repl.vendor.dto.request.RoleRequest;
import com.repl.vendor.dto.response.RoleResponse;

public interface RoleService {

	List<RoleResponse> list();

	RoleResponse create(RoleRequest request);

	RoleResponse update(long id, RoleRequest request);
}