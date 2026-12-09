package com.repl.vendor.service.impl;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.request.CategoryRequest;
import com.repl.vendor.dto.response.CategoryResponse;
import com.repl.vendor.exception.ApiException;
import com.repl.vendor.model.Category;
import com.repl.vendor.repository.CategoryRepository;
import com.repl.vendor.service.CategoryService;
import com.repl.vendor.util.Stamp;
import com.repl.vendor.util.Text;

@Service
@Transactional
public class CategoryServiceImpl implements CategoryService {

	private final CategoryRepository repository;

	public CategoryServiceImpl(CategoryRepository repository) {
		this.repository = repository;
	}

	@Override
	@Transactional(readOnly = true)
	public List<CategoryResponse> list() {
		return repository.findAllByOrderByNameAsc().stream().map(CategoryResponse::of).toList();
	}

	@Override
	public CategoryResponse create(CategoryRequest request, Long actor) {
		var name = request.name().trim();
		rejectDuplicate(name, null);
		var stamp = Stamp.now();
		var c = new Category();
		c.setName(name);
		c.setDescription(Text.orElse(request.description(), name));
		c.setStatus(Objects.requireNonNullElse(request.status(), Status.ACTIVE));
		c.setRegBy(actor == null ? null : String.valueOf(actor));
		c.setRegDate(stamp.date());
		c.setRegTime(stamp.time());
		return CategoryResponse.of(repository.save(c));
	}

	@Override
	public CategoryResponse update(long id, CategoryRequest request) {
		var c = repository.findById(id).orElseThrow(() -> ApiException.notFound("Category"));
		var name = request.name().trim();
		rejectDuplicate(name, id);
		c.setName(name);
		c.setDescription(Text.orElse(request.description(), name));
		if (request.status() != null) {
			c.setStatus(request.status());
		}
		return CategoryResponse.of(c);
	}

	/** Names compare trimmed and case-insensitive ("IT " and "it" are the same category). */
	private void rejectDuplicate(String name, Long exceptId) {
		repository.findAll().stream()
				.filter(c -> !Objects.equals(c.getId(), exceptId) && Text.same(c.getName(), name))
				.findFirst()
				.ifPresent(c -> {
					throw ApiException.conflict("Category \"" + c.getName().trim() + "\" already exists.");
				});
	}
}
