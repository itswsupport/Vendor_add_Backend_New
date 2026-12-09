package com.repl.vendor.service;

import java.util.List;

import com.repl.vendor.dto.request.CategoryRequest;
import com.repl.vendor.dto.response.CategoryResponse;

public interface CategoryService {

	List<CategoryResponse> list();

	CategoryResponse create(CategoryRequest request, Long actor);

	CategoryResponse update(long id, CategoryRequest request);
}