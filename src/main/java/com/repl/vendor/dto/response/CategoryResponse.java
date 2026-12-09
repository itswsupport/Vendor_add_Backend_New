package com.repl.vendor.dto.response;

import com.repl.vendor.model.Category;

public record CategoryResponse(Long id, String name, String description, Integer status) {

	public static CategoryResponse of(Category c) {
		return new CategoryResponse(c.getId(), trim(c.getName()), c.getDescription(), c.getStatus());
	}

	static String trim(String s) {
		return s == null ? null : s.trim();
	}
}
