package com.repl.vendor.service.impl;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.repl.vendor.constant.ApprovalLevel;
import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.request.ReportingLevelRequest;
import com.repl.vendor.dto.response.LevelResponse;
import com.repl.vendor.dto.response.ReportingLevelResponse;
import com.repl.vendor.exception.ApiException;
import com.repl.vendor.model.ReportingLevel;
import com.repl.vendor.repository.CategoryRepository;
import com.repl.vendor.repository.LevelMasterRepository;
import com.repl.vendor.repository.ReportingLevelRepository;
import com.repl.vendor.service.EmployeeService;
import com.repl.vendor.service.ReportingLevelService;
import com.repl.vendor.util.Stamp;
import com.repl.vendor.util.Text;

/**
 * Who approves at which level. Levels 1–3 are set per category (one approver per category and
 * level); level 4, the budget controller, is one approver for every category.
 */
@Service
@Transactional
public class ReportingLevelServiceImpl implements ReportingLevelService {

	private final ReportingLevelRepository repository;
	private final LevelMasterRepository levels;
	private final CategoryRepository categories;
	private final EmployeeService employees;

	public ReportingLevelServiceImpl(ReportingLevelRepository repository, LevelMasterRepository levels,
			CategoryRepository categories, EmployeeService employees) {
		this.repository = repository;
		this.levels = levels;
		this.categories = categories;
		this.employees = employees;
	}

	@Override
	@Transactional(readOnly = true)
	public List<ReportingLevelResponse> list() {
		var rows = repository.findAllByOrderByLevelAscCategoryNameAsc();
		var people = employees.byCodes(rows.stream().map(ReportingLevel::getAuthorityEmpCode).toList());
		return rows.stream().map(r -> ReportingLevelResponse.of(r, people.get(r.getAuthorityEmpCode()))).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<LevelResponse> levels() {
		return levels.findAllByOrderByLevelAsc().stream().map(LevelResponse::of).toList();
	}

	@Override
	public ReportingLevelResponse create(ReportingLevelRequest request, Long actor) {
		var categoryName = validate(request, null);
		var stamp = Stamp.now();
		var r = new ReportingLevel();
		apply(r, request, categoryName);
		r.setStatus(Objects.requireNonNullElse(request.status(), Status.ACTIVE));
		r.setRegBy(actor == null ? null : String.valueOf(actor));
		r.setRegDate(stamp.date());
		r.setRegTime(stamp.time());
		return toResponse(repository.save(r));
	}

	@Override
	public ReportingLevelResponse update(long id, ReportingLevelRequest request) {
		var r = repository.findById(id).orElseThrow(() -> ApiException.notFound("Reporting level"));
		var categoryName = validate(request, id);
		apply(r, request, categoryName);
		if (request.status() != null) {
			r.setStatus(request.status());
		}
		return toResponse(r);
	}

	/** Checks the request and returns the category name to store (null for level 4). */
	private String validate(ReportingLevelRequest request, Long exceptId) {
		if (employees.find(request.authorityEmpCode()).isEmpty()) {
			throw ApiException.notFound("Employee " + request.authorityEmpCode());
		}
		var level = ApprovalLevel.of(request.level());
		if (!level.perCategory()) {
			repository.findByLevelOrderByIdAsc(level.code()).stream()
					.filter(r -> !Objects.equals(r.getId(), exceptId))
					.findFirst()
					.ifPresent(r -> {
						throw ApiException.conflict("Level " + level.code() + " already has an approver.");
					});
			return Text.trimToNull(request.categoryName());
		}
		if (Text.isBlank(request.categoryName())) {
			throw ApiException.badRequest("Select the category for level " + level.code() + ".");
		}
		var category = categories.findAll().stream().filter(c -> Text.same(c.getName(), request.categoryName()))
				.findFirst().orElseThrow(() -> ApiException.notFound("Category \"" + request.categoryName().trim() + "\""));
		repository.findByCategoryAndLevel(category.getName(), level.code()).stream()
				.filter(r -> !Objects.equals(r.getId(), exceptId))
				.findFirst()
				.ifPresent(r -> {
					throw ApiException.conflict("Category \"" + category.getName().trim() + "\" already has a level "
							+ level.code() + " approver.");
				});
		// Stored exactly as the category's own name, so the approval flow finds it.
		return category.getName();
	}

	private static void apply(ReportingLevel r, ReportingLevelRequest request, String categoryName) {
		r.setAuthorityEmpCode(request.authorityEmpCode());
		r.setLevel(request.level());
		r.setCategoryName(categoryName);
		r.setDescription(Text.trimToNull(request.description()));
	}

	private ReportingLevelResponse toResponse(ReportingLevel r) {
		return ReportingLevelResponse.of(r, employees.find(r.getAuthorityEmpCode()).orElse(null));
	}
}
