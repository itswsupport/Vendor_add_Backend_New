package com.repl.vendor.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.repl.vendor.constant.ApprovalFlow;
import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.request.LoginAccessRequest;
import com.repl.vendor.dto.response.LoginAccessResponse;
import com.repl.vendor.dto.response.PlantResponse;
import com.repl.vendor.exception.ApiException;
import com.repl.vendor.model.Category;
import com.repl.vendor.model.Employee;
import com.repl.vendor.model.LoginAccess;
import com.repl.vendor.model.Role;
import com.repl.vendor.model.SubCategory;
import com.repl.vendor.repository.CategoryRepository;
import com.repl.vendor.repository.LoginAccessRepository;
import com.repl.vendor.repository.RoleRepository;
import com.repl.vendor.repository.SubCategoryRepository;
import com.repl.vendor.service.EmployeeService;
import com.repl.vendor.service.LoginAccessService;
import com.repl.vendor.service.PlantService;
import com.repl.vendor.util.IdList;
import com.repl.vendor.util.Stamp;

/**
 * Login access: ONE row per employee. Their roles ("1,7"), plants, categories and sub categories
 * are stored in that row as comma-separated ids ("1,2,3"). Giving another role = editing that row.
 *
 * Every rule the screen enforces is checked again here, each with its own message: every plant
 * belongs to one of the selected companies (each of which has a plant ticked), every sub category to a ticked category, a ticked category that has
 * sub categories has at least one of them ticked, role / categories are Active (a row keeps an
 * old value that has since been made Inactive), and an employee holds a role only once.
 */
@Service
@Transactional
public class LoginAccessServiceImpl implements LoginAccessService {

	private final LoginAccessRepository repository;
	private final RoleRepository roles;
	private final CategoryRepository categories;
	private final SubCategoryRepository subCategories;
	private final EmployeeService employees;
	private final PlantService plants;
	private final LoginAccessRoles loginRoles;

	public LoginAccessServiceImpl(LoginAccessRepository repository, RoleRepository roles,
			CategoryRepository categories, SubCategoryRepository subCategories, EmployeeService employees,
			PlantService plants, LoginAccessRoles loginRoles) {
		this.loginRoles = loginRoles;
		this.repository = repository;
		this.roles = roles;
		this.categories = categories;
		this.subCategories = subCategories;
		this.employees = employees;
		this.plants = plants;
	}

	@Override
	@Transactional(readOnly = true)
	public List<LoginAccessResponse> list() {
		return toResponses(repository.findAllByOrderByIdAsc());
	}

	@Override
	public LoginAccessResponse create(LoginAccessRequest request, Long actor) {
		validate(request, null);
		// ONE row per employee: a new role goes into their existing row's role_id ("1,7").
		if (!repository.findByEmpCodeOrderByIdAsc(request.empCode()).isEmpty()) {
			throw ApiException.conflict("This employee already has a Login Access row. Edit that row and tick the "
					+ "new role there — it is added to the same row.");
		}
		rejectSecondApprover(request, null, true);
		var stamp = Stamp.now();
		var a = new LoginAccess();
		apply(a, request);
		a.setStatus(Status.ACTIVE);
		a.setRegBy(actor == null ? null : String.valueOf(actor));
		a.setRegDate(stamp.date());
		a.setRegTime(stamp.time());
		return reload(repository.save(a).getId());
	}

	@Override
	public LoginAccessResponse update(long id, LoginAccessRequest request) {
		var a = repository.findById(id).orElseThrow(() -> ApiException.notFound("Login access"));
		validate(request, a);
		// Older employees may still have one row per role: a role must not be in two of their rows.
		var wanted = request.roleIdsOrSingle();
		var roleById = loginRoles.roleById();
		for (var other : repository.findByEmpCodeOrderByIdAsc(request.empCode())) {
			if (Objects.equals(other.getId(), id)) {
				continue;
			}
			var clash = other.getRoleIds().stream().filter(wanted::contains)
					.map(rid -> roleById.containsKey(rid) ? trim(roleById.get(rid).getName()) : String.valueOf(rid))
					.toList();
			if (!clash.isEmpty()) {
				throw ApiException.conflict("This employee already has " + String.join(", ", clash)
						+ " in another Login Access row. Untick it here, or remove it from that row first.");
			}
		}
		var status = request.status() != null ? request.status() : a.getStatus();
		rejectSecondApprover(request, id, !Objects.equals(status, Status.INACTIVE));
		apply(a, request);
		if (request.status() != null) {
			a.setStatus(request.status());
		}
		repository.flush();
		return reload(id);
	}

	/** @param editing the row being edited (null when adding) — it may keep values made Inactive since */
	private void validate(LoginAccessRequest r, LoginAccess editing) {
		var companyIds = IdList.parse(IdList.join(r.companyIds()));
		var plantIds = IdList.parse(IdList.join(r.plantIds()));
		var categoryIds = IdList.parse(IdList.join(r.categoryIds()));
		var subCategoryIds = IdList.parse(IdList.join(r.subCategoryIdsOrEmpty()));

		// Companies and plants: every company exists (has active plants), every plant belongs to
		// one of the selected companies, and every selected company has at least one plant ticked.
		var plantById = plants.plants(null).stream()
				.collect(Collectors.toMap(PlantResponse::plantId, Function.identity(), (x, y) -> x));
		for (var companyId : companyIds) {
			var ofCompany = plantById.values().stream().filter(p -> Objects.equals(p.companyId(), companyId)).toList();
			if (ofCompany.isEmpty()) {
				throw ApiException.notFound("Company " + companyId);
			}
			if (ofCompany.stream().noneMatch(p -> plantIds.contains(p.plantId()))) {
				throw ApiException.badRequest("Select at least one plant of \"" + trim(ofCompany.getFirst().companyName()) + "\".");
			}
		}
		for (var pid : plantIds) {
			var plant = plantById.get(pid);
			if (plant == null || !companyIds.contains(plant.companyId())) {
				throw ApiException.badRequest("Every selected plant must belong to one of the selected companies.");
			}
		}

		// Employee.
		if (employees.find(r.empCode()).isEmpty()) {
			throw ApiException.notFound("Employee " + r.empCode());
		}

		// Roles: at least one; each exists and is Active, unless the edited row already had it.
		var roleIds = r.roleIdsOrSingle();
		if (roleIds.isEmpty()) {
			throw ApiException.badRequest("Select at least one role.");
		}
		var oldRoles = editing == null ? List.<Long>of() : editing.getRoleIds();
		var roleById = roles.findAllById(roleIds).stream()
				.collect(Collectors.toMap(Role::getId, Function.identity()));
		for (var rid : roleIds) {
			var role = roleById.get(rid);
			if (role == null) {
				throw ApiException.notFound("Role " + rid);
			}
			if (!oldRoles.contains(rid) && Objects.equals(role.getStatus(), Status.INACTIVE)) {
				throw ApiException.badRequest("Role \"" + trim(role.getName()) + "\" is inactive.");
			}
		}

		// Categories: each exists and is Active (or was already on the edited row).
		var oldCategories = editing == null ? List.<Long>of() : editing.getCategoryIds();
		var categoryById = categories.findAllById(categoryIds).stream()
				.collect(Collectors.toMap(Category::getId, Function.identity()));
		for (var cid : categoryIds) {
			var category = categoryById.get(cid);
			if (category == null) {
				throw ApiException.notFound("Category " + cid);
			}
			if (!oldCategories.contains(cid) && Objects.equals(category.getStatus(), Status.INACTIVE)) {
				throw ApiException.badRequest("Category \"" + category.getName().trim() + "\" is inactive.");
			}
		}

		// Sub categories: each exists and belongs to one of the ticked categories.
		var subById = subCategories.findAllById(subCategoryIds).stream()
				.collect(Collectors.toMap(SubCategory::getId, Function.identity()));
		for (var sid : subCategoryIds) {
			var sub = subById.get(sid);
			if (sub == null) {
				throw ApiException.notFound("Sub category " + sid);
			}
			if (!categoryIds.contains(sub.getCategoryId())) {
				throw ApiException.badRequest("Sub category \"" + sub.getName().trim()
						+ "\" does not belong to any of the selected categories.");
			}
		}

		// A ticked category that has (active) sub categories needs at least one of them ticked.
		for (var cid : categoryIds) {
			boolean anyTicked = subCategoryIds.stream().anyMatch(sid -> Objects.equals(subById.get(sid).getCategoryId(), cid));
			if (!anyTicked) {
				boolean hasSubs = subCategories.findByCategoryIdOrderByNameAsc(cid).stream()
						.anyMatch(s -> !Objects.equals(s.getStatus(), Status.INACTIVE));
				if (hasSubs) {
					throw ApiException.badRequest("Select at least one sub category of \""
							+ categoryById.get(cid).getName().trim() + "\".");
				}
			}
		}
	}

	/**
	 * ONE approver per level for the same requests: an Active Approver-1 / 2 / 3 must not share a
	 * sub category AND a plant with another employee's Active row holding the same role — a
	 * request would then match two approvers. The existing one must be made Inactive (or have the
	 * role / that category unticked) first. Different plants or sub categories are fine.
	 *
	 * @param selfId the row being edited (null when adding)
	 * @param active whether the row will be Active after saving (an Inactive row never clashes)
	 */
	private void rejectSecondApprover(LoginAccessRequest r, Long selfId, boolean active) {
		if (!active) {
			return;
		}
		var roleById = loginRoles.roleById();
		var wantedNames = r.roleIdsOrSingle().stream()
				.map(roleById::get)
				.filter(role -> role != null && role.getName() != null)
				.map(role -> role.getName().trim())
				.toList();
		var subs = IdList.parse(IdList.join(r.subCategoryIdsOrEmpty()));
		var plantIds = IdList.parse(IdList.join(r.plantIds()));

		for (var level : ApprovalFlow.CHAIN) {
			var roleName = level.role().dbName();
			if (wantedNames.stream().noneMatch(n -> n.equalsIgnoreCase(roleName))) {
				continue;
			}
			for (var other : loginRoles.activeRowsWithRole(roleName)) {
				if (Objects.equals(other.getId(), selfId) || Objects.equals(other.getEmpCode(), r.empCode())) {
					continue;
				}
				var sharedSubs = subs.stream().filter(other.getSubCategoryIds()::contains).toList();
				var sharedPlants = plantIds.stream().filter(other.getPlantIds()::contains).toList();
				if (sharedSubs.isEmpty() || sharedPlants.isEmpty()) {
					continue;
				}
				throw ApiException.conflict(clashMessage(ApprovalFlow.label(level), other, sharedSubs, sharedPlants));
			}
		}
	}

	private String clashMessage(String label, LoginAccess other, List<Long> sharedSubs, List<Long> sharedPlants) {
		var subRows = subCategories.findAllById(sharedSubs);
		var categoryNames = categories.findAllById(subRows.stream().map(s -> (long) s.getCategoryId()).distinct().toList())
				.stream().map(c -> trim(c.getName())).sorted().toList();
		var subNames = subRows.stream().map(s -> trim(s.getName())).sorted().toList();
		var plantCodes = plants.plants(null).stream()
				.filter(p -> sharedPlants.contains(p.plantId()))
				.map(PlantResponse::plantCode)
				.sorted()
				.toList();
		var person = employees.byCodes(List.of(other.getEmpCode())).get(other.getEmpCode());
		var who = (person == null ? "" : person.fullName() + " ") + "(" + other.getEmpCode() + ")";
		return label + " is already set for category " + few(categoryNames) + ", sub-category " + few(subNames)
				+ " and plant " + few(plantCodes) + ": " + who + ". First make that Login Access row Inactive "
				+ "(or untick " + label + " there), then you can set the new " + label + ".";
	}

	/** "A, B, C" — at most 5 names, then "and N more". */
	private static String few(List<String> names) {
		var shown = String.join(", ", names.stream().limit(5).toList());
		return names.size() > 5 ? shown + " and " + (names.size() - 5) + " more" : shown;
	}

	private static void apply(LoginAccess a, LoginAccessRequest r) {
		a.setCompanyIds(r.companyIds());
		a.setPlantIds(r.plantIds());
		a.setEmpCode(r.empCode());
		a.setRoleIds(r.roleIdsOrSingle());
		a.setCategoryIds(r.categoryIds());
		a.setSubCategoryIds(r.subCategoryIdsOrEmpty());
	}

	private LoginAccessResponse reload(Long id) {
		return toResponses(List.of(repository.findById(id).orElseThrow())).getFirst();
	}

	/** Rows -> responses, with every id turned into its code / name (lookups loaded once). */
	private List<LoginAccessResponse> toResponses(List<LoginAccess> rows) {
		Map<Long, Employee> people = employees.byCodes(rows.stream().map(LoginAccess::getEmpCode).toList());
		Map<Long, PlantResponse> plantById = plants.plants(null).stream()
				.collect(Collectors.toMap(PlantResponse::plantId, Function.identity(), (x, y) -> x));
		Map<Long, String> categoryName = categories.findAll().stream()
				.collect(Collectors.toMap(Category::getId, c -> trim(c.getName())));
		Map<Long, String> subName = subCategories.findAll().stream()
				.collect(Collectors.toMap(SubCategory::getId, s -> trim(s.getName())));
		Map<Long, Role> roleById = loginRoles.roleById();
		// The company's name, from any of its plants.
		Map<Long, String> companyName = plantById.values().stream()
				.filter(p -> p.companyId() != null)
				.collect(Collectors.toMap(PlantResponse::companyId, PlantResponse::companyName, (x, y) -> x));

		return rows.stream().map(a -> {
			var person = people.get(a.getEmpCode());
			var companyIds = a.getCompanyIds();
			var plantIds = a.getPlantIds();
			var categoryIds = a.getCategoryIds();
			var subIds = a.getSubCategoryIds();
			var roleIds = a.getRoleIds();
			// A role id no longer in Role Master shows as the id itself.
			var roleNames = roleIds.stream()
					.map(rid -> roleById.containsKey(rid) ? trim(roleById.get(rid).getName()) : String.valueOf(rid))
					.toList();
			return new LoginAccessResponse(a.getId(), a.getEmpCode(),
					person == null ? null : person.fullName(),
					companyIds, companyIds.stream().map(cid -> trim(companyName.getOrDefault(cid, String.valueOf(cid)))).toList(),
					plantIds, plantIds.stream().map(pid -> plantById.containsKey(pid) ? plantById.get(pid).plantCode() : String.valueOf(pid)).toList(),
					roleIds.isEmpty() ? null : roleIds.getFirst(), roleNames.isEmpty() ? null : String.join(", ", roleNames),
					roleIds, roleNames,
					categoryIds, categoryIds.stream().map(cid -> categoryName.getOrDefault(cid, String.valueOf(cid))).toList(),
					subIds, subIds.stream().map(sid -> subName.getOrDefault(sid, String.valueOf(sid))).toList(),
					a.getStatus());
		}).toList();
	}

	private static String trim(String s) {
		return s == null ? null : s.trim();
	}
}
