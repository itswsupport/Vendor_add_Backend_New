package com.repl.vendor.service.impl;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.request.SubCategoryRequest;
import com.repl.vendor.dto.response.SubCategoryResponse;
import com.repl.vendor.exception.ApiException;
import com.repl.vendor.model.SubCategory;
import com.repl.vendor.repository.CategoryRepository;
import com.repl.vendor.repository.SubCategoryRepository;
import com.repl.vendor.service.SubCategoryService;
import com.repl.vendor.util.Stamp;
import com.repl.vendor.util.Text;

@Service
@Transactional
public class SubCategoryServiceImpl implements SubCategoryService {

	private final SubCategoryRepository repository;
	private final CategoryRepository categories;

	public SubCategoryServiceImpl(SubCategoryRepository repository, CategoryRepository categories) {
		this.repository = repository;
		this.categories = categories;
	}

	@Override
	@Transactional(readOnly = true)
	public List<SubCategoryResponse> list() {
		return repository.findAllByOrderByNameAsc().stream().map(SubCategoryResponse::of).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<SubCategoryResponse> byCategory(long categoryId) {
		return repository.findByCategoryIdOrderByNameAsc(categoryId).stream().map(SubCategoryResponse::of).toList();
	}

	@Override
	public SubCategoryResponse create(SubCategoryRequest request, Long actor) {
		requireCategory(request.categoryId());
		var name = request.name().trim();
		rejectDuplicate(request.categoryId(), name, null);
		var stamp = Stamp.now();
		var s = new SubCategory();
		s.setCategoryId(request.categoryId());
		s.setName(name);
		s.setStatus(Objects.requireNonNullElse(request.status(), Status.ACTIVE));
		s.setRegBy(actor == null ? null : String.valueOf(actor));
		s.setRegDate(stamp.date());
		s.setRegTime(stamp.time());
		var saved = repository.save(s);
		return reload(saved.getId());
	}

	@Override
	public SubCategoryResponse update(long id, SubCategoryRequest request) {
		var s = repository.findById(id).orElseThrow(() -> ApiException.notFound("Sub category"));
		requireCategory(request.categoryId());
		var name = request.name().trim();
		rejectDuplicate(request.categoryId(), name, id);
		s.setCategoryId(request.categoryId());
		s.setName(name);
		if (request.status() != null) {
			s.setStatus(request.status());
		}
		repository.flush();
		return reload(id);
	}

	private void requireCategory(Long categoryId) {
		if (!categories.existsById(categoryId)) {
			throw ApiException.notFound("Category");
		}
	}

	/** The same name may exist under two categories, but not twice under one. */
	private void rejectDuplicate(Long categoryId, String name, Long exceptId) {
		repository.findByCategoryIdOrderByNameAsc(categoryId).stream()
				.filter(s -> !Objects.equals(s.getId(), exceptId) && Text.same(s.getName(), name))
				.findFirst()
				.ifPresent(s -> {
					throw ApiException.conflict("\"" + s.getName().trim() + "\" already exists in this category.");
				});
	}

	/** Re-read with its category so the response carries the category name. */
	private SubCategoryResponse reload(Long id) {
		return repository.findById(id).map(SubCategoryResponse::of).orElseThrow();
	}
}
