package com.repl.vendor.dto.request;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/**
 * POST /login-access, PUT /login-access/{id} — give an employee one or more roles, for one or more
 * companies, one or more plants (of those companies), one or more categories and their sub categories. Saved as ONE row, the lists
 * comma-separated ("1,2,3").
 *
 *   subCategoryIds  the ticked sub categories (of any ticked category). A ticked category that
 *                   has sub categories needs at least one of them; a category with none needs none.
 *   status          applies on update (a new row is always Active).
 */
public record LoginAccessRequest(
		@NotEmpty(message = "Select at least one company.") List<@NotNull Long> companyIds,
		@NotEmpty(message = "Select at least one plant.") List<@NotNull Long> plantIds,
		@NotNull(message = "Select an employee.") Long empCode,
		Long roleId,
		List<@NotNull Long> roleIds,
		@NotEmpty(message = "Select at least one category.") List<@NotNull Long> categoryIds,
		List<@NotNull Long> subCategoryIds,
		@Min(0) @Max(1) Integer status) {

	/**
	 * The ticked roles, saved in the row's role_id as "1,7". roleIds is what the screen sends; a
	 * single roleId (older callers) is accepted too. Empty when neither was sent.
	 */
	public List<Long> roleIdsOrSingle() {
		if (roleIds != null && !roleIds.isEmpty()) {
			return roleIds.stream().distinct().toList();
		}
		return roleId == null ? List.of() : List.of(roleId);
	}

	/** Never null — an empty list when no sub category was sent. */
	public List<Long> subCategoryIdsOrEmpty() {
		return subCategoryIds == null ? List.of() : subCategoryIds;
	}
}
