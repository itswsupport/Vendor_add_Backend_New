package com.repl.vendor.service.impl;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.repl.vendor.constant.BuiltInRole;
import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.request.RoleRequest;
import com.repl.vendor.dto.response.RoleResponse;
import com.repl.vendor.exception.ApiException;
import com.repl.vendor.model.Role;
import com.repl.vendor.repository.RoleRepository;
import com.repl.vendor.service.RoleService;
import com.repl.vendor.util.Text;

/**
 * Role master. Names are stored upper-case like the existing ones (HIGHER-AUTHORITY).
 * Built-in roles cannot be renamed: the frontend picks each user's dashboard by those names.
 */
@Service
@Transactional
public class RoleServiceImpl implements RoleService {

	private final RoleRepository repository;

	public RoleServiceImpl(RoleRepository repository) {
		this.repository = repository;
	}

	@Override
	@Transactional(readOnly = true)
	public List<RoleResponse> list() {
		return repository.findAllByOrderByIdAsc().stream().map(RoleResponse::of).toList();
	}

	@Override
	public RoleResponse create(RoleRequest request) {
		var name = request.name().trim().toUpperCase(Locale.ROOT);
		rejectDuplicate(name, null);
		var r = new Role();
		r.setName(name);
		r.setDescription(Text.orElse(request.description(), name));
		r.setStatus(Status.ACTIVE);
		return RoleResponse.of(repository.save(r));
	}

	@Override
	public RoleResponse update(long id, RoleRequest request) {
		var r = repository.findById(id).orElseThrow(() -> ApiException.notFound("Role"));
		var name = request.name().trim().toUpperCase(Locale.ROOT);
		if (BuiltInRole.isBuiltIn(r.getName()) && !Text.same(r.getName(), name)) {
			throw ApiException.badRequest("\"" + r.getName() + "\" is a built-in role and cannot be renamed.");
		}
		rejectDuplicate(name, id);
		r.setName(name);
		r.setDescription(Text.orElse(request.description(), name));
		if (request.status() != null) {
			r.setStatus(request.status());
		}
		return RoleResponse.of(r);
	}

	private void rejectDuplicate(String name, Long exceptId) {
		repository.findAll().stream()
				.filter(r -> !Objects.equals(r.getId(), exceptId) && Text.same(r.getName(), name))
				.findFirst()
				.ifPresent(r -> {
					throw ApiException.conflict("Role \"" + r.getName() + "\" already exists.");
				});
	}
}
