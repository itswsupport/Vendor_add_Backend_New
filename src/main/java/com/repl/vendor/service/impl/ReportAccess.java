package com.repl.vendor.service.impl;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.repl.vendor.constant.BuiltInRole;
import com.repl.vendor.dto.response.PlantResponse;
import com.repl.vendor.model.Employee;
import com.repl.vendor.model.LoginAccess;
import com.repl.vendor.model.SubCategory;
import com.repl.vendor.model.VendorRequest;
import com.repl.vendor.repository.SubCategoryRepository;
import com.repl.vendor.service.PlantService;

/**
 * What a Vendor Reports viewer may see — decided ONLY by their Login Access row(s)
 * (vas_user_role_access, Active, on an Active role).
 *
 * Only REPORT-VIEWER rows count (ADMIN / MD / JMD alone give no report access).
 *
 * REPORT-VIEWER row: a request is in scope when ONE row has:
 *   - the request's category ticked                       (category_id list)
 *   - its sub category ticked — unless that row ticked no sub category of that category
 *     (a category without sub categories needs none, as on the Login Access screen)
 *   - the requester's plant ticked                         (plant_id list)
 *
 * Plants: as for approvers (LoginAccessApprovers) — the requester's plant is emp_details_mst →
 * db_ems.plant_mst, Login Access stores db_all_master.plant_mst ids, so they are matched by CODE.
 * A requester with no plant, or a request with no category, is never in scope.
 */
@Component
public class ReportAccess {

	private final LoginAccessRoles roles;
	private final SubCategoryRepository subCategories;
	private final PlantService plants;

	public ReportAccess(LoginAccessRoles roles, SubCategoryRepository subCategories, PlantService plants) {
		this.roles = roles;
		this.subCategories = subCategories;
		this.plants = plants;
	}

	/**
	 * One employee's report scope, from their Active rows on Active roles:
	 *   REPORT-VIEWER row    its plants + categories + sub categories.
	 * A row with no plant (rows made before 2026-11-18) gives nothing. Empty scope = nothing to
	 * show: no such row, or it was removed / made Inactive since login.
	 */
	public Scope scopeOf(long empCode) {
		var roleById = roles.roleById();
		// Each Active row with the names of its Active roles (one row can hold several: "1,7").
		Map<LoginAccess, List<String>> rows = new LinkedHashMap<>();
		for (var a : roles.activeRowsOf(empCode)) {
			var names = LoginAccessRoles.activeNames(a, roleById);
			if (isReportRow(names)) {
				rows.put(a, names);
			}
		}
		if (rows.isEmpty()) {
			return new Scope(List.of());
		}

		Map<Long, String> plantCode = plants.plants(null).stream()
				.filter(p -> p.plantCode() != null)
				.collect(Collectors.toMap(PlantResponse::plantId, p -> code(p.plantCode()), (x, y) -> x));
		var allSubIds = rows.keySet().stream().flatMap(a -> a.getSubCategoryIds().stream()).distinct().toList();
		Map<Long, Long> categoryOfSub = subCategories.findAllById(allSubIds).stream()
				.filter(s -> s.getCategoryId() != null)
				.collect(Collectors.toMap(SubCategory::getId, SubCategory::getCategoryId));

		return new Scope(rows.entrySet().stream()
				.map(e -> row(e.getKey(), e.getValue(), plantCode, categoryOfSub))
				.filter(r -> !r.plantCodes().isEmpty())
				.toList());
	}

	/** A row holding REPORT-VIEWER (alone or with other roles, e.g. "1,12"). */
	private static boolean isReportRow(List<String> roleNames) {
		return roleNames.stream().anyMatch(BuiltInRole.VENDOR_REPORT::matches);
	}

	/** The row's plants + categories + sub categories (also when it holds ADMIN as well). */
	private static Row row(LoginAccess a, List<String> roleNames, Map<Long, String> plantCode,
			Map<Long, Long> categoryOfSub) {
		var codes = a.getPlantIds().stream().map(plantCode::get).filter(Objects::nonNull).collect(Collectors.toSet());
		var subs = new HashSet<>(a.getSubCategoryIds());
		var categoriesWithSubs = subs.stream().map(categoryOfSub::get).filter(Objects::nonNull).collect(Collectors.toSet());
		return new Row(codes, false, new HashSet<>(a.getCategoryIds()), subs, categoriesWithSubs);
	}

	private static String code(String s) {
		return s == null ? null : s.trim().toUpperCase(Locale.ROOT);
	}

	/** All VENDOR-REPORT rows of one employee; a request is in scope when any row covers it. */
	public record Scope(List<Row> rows) {

		public boolean isEmpty() {
			return rows.isEmpty();
		}

		/** @param requester the employee who raised the request (their plant is used); may be null */
		public boolean covers(VendorRequest v, Employee requester) {
			if (v == null || requester == null || requester.getPlant() == null) {
				return false;
			}
			return covers(requester.getPlant().getCode(), v.getCategoryId(), v.getSubCategoryId());
		}

		/** The same check on a list row (DTO projection): the requester's plant code + the request's category. */
		public boolean covers(String requesterPlantCode, Integer categoryId, Integer subCategoryId) {
			if (categoryId == null) {
				return false;
			}
			var plant = code(requesterPlantCode);
			if (plant == null || plant.isEmpty()) {
				return false;
			}
			long category = categoryId.longValue();
			Long sub = subCategoryId == null ? null : subCategoryId.longValue();
			return rows.stream().anyMatch(r -> r.covers(plant, category, sub));
		}
	}

	/**
	 * One Login Access row: plant codes, and (unless plantOnly) categories, sub categories and the
	 * categories it ticked sub categories of.
	 */
	public record Row(Set<String> plantCodes, boolean plantOnly, Set<Long> categoryIds, Set<Long> subCategoryIds,
			Set<Long> categoriesWithSubs) {

		boolean covers(String plant, long category, Long sub) {
			if (!plantCodes.contains(plant)) {
				return false;
			}
			if (plantOnly) {
				return true;
			}
			if (!categoryIds.contains(category)) {
				return false;
			}
			// Sub categories of this category were ticked → the request's must be one of them.
			return !categoriesWithSubs.contains(category) || (sub != null && subCategoryIds.contains(sub));
		}
	}
}
