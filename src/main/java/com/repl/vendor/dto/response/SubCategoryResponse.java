package com.repl.vendor.dto.response;

import com.repl.vendor.model.SubCategory;

public record SubCategoryResponse(Long id, Long categoryId, String categoryName, String name, Integer status) {

	public static SubCategoryResponse of(SubCategory s) {
		var c = s.getCategory();
		return new SubCategoryResponse(s.getId(), s.getCategoryId(), c == null ? null : CategoryResponse.trim(c.getName()),
				CategoryResponse.trim(s.getName()), s.getStatus());
	}
}
