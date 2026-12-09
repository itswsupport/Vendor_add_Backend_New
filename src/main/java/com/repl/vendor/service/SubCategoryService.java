package com.repl.vendor.service;

import java.util.List;

import com.repl.vendor.dto.request.SubCategoryRequest;
import com.repl.vendor.dto.response.SubCategoryResponse;

public interface SubCategoryService {

	List<SubCategoryResponse> list();

	List<SubCategoryResponse> byCategory(long categoryId);

	SubCategoryResponse create(SubCategoryRequest request, Long actor);

	SubCategoryResponse update(long id, SubCategoryRequest request);
}