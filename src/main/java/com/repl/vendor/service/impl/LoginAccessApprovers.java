package com.repl.vendor.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.repl.vendor.constant.ApprovalFlow;
import com.repl.vendor.constant.ApprovalLevel;
import com.repl.vendor.dto.response.PlantResponse;
import com.repl.vendor.exception.ApiException;
import com.repl.vendor.model.Employee;
import com.repl.vendor.model.LoginAccess;
import com.repl.vendor.model.Plant;
import com.repl.vendor.repository.EmployeeRepository;
import com.repl.vendor.service.PlantService;

/**
 * Who approves a request at each level — decided ONLY by Login Access (vas_user_role_access).
 * vas_reporting_level_mst is no longer used for this.
 *
 * The approver of a level is the first Active row (lowest id) that:
 *   - holds the level's role            (APPROVER-1 / 2 / 3 — its id is in the row's role_id list)
 *   - has the request's category ticked (category_id list)
 *   - has the request's sub category    (sub_category_id list)
 *   - has the requester's plant ticked  (plant_id list)
 * The requester is never their own approver: their row is passed over.
 *
 * DYNAMIC FLOW (2026-12-02): a level with no such row (not set, or set Inactive) is SKIPPED and
 * the request goes to the next level that has one — see {@link #route}. Only when no level after
 * the current one has an approver: on send / re-submit the request is refused, on approve the
 * approval is the final one.
 *
 * Plants: the requester's plant comes from emp_details_mst → db_ems.plant_mst, but Login Access
 * stores db_all_master.plant_mst ids. The two tables number plants differently (id 5 is 1005 in
 * one and 1041 in the other), so the plant is matched by plant CODE.
 */
@Component
public class LoginAccessApprovers {

	/** A level passed over, and why (shown in the Approval History). */
	public record Skip(ApprovalLevel level, String reason) {
	}

	/**
	 * Where the request goes after a level: the levels skipped on the way, then the next level and
	 * its approver — or no next level (level empty) when every later level was skipped.
	 */
	public record Route(List<Skip> skipped, Optional<ApprovalLevel> level, Long approver, String where) {
	}

	private final LoginAccessRoles access;
	private final EmployeeRepository employees;
	private final PlantService plants;

	public LoginAccessApprovers(LoginAccessRoles access, EmployeeRepository employees, PlantService plants) {
		this.access = access;
		this.employees = employees;
		this.plants = plants;
	}

	/**
	 * The next level AFTER {@code afterLevel} (0 = from the start: send / re-submit) that has an
	 * approver in Login Access, with the levels skipped before it. Nothing is written here.
	 */
	public Route route(long requesterCode, Integer categoryId, String categoryName, Integer subCategoryId,
			String subCategoryName, int afterLevel) {
		var plant = requesterPlant(requesterCode);
		var plantId = plantIdOf(plant);
		var where = " for the category \"" + trim(categoryName) + "\", sub-category \"" + trim(subCategoryName)
				+ "\" and plant " + plant.getCode().trim();

		var skipped = new ArrayList<Skip>();
		for (var level : ApprovalFlow.CHAIN) {
			if (level.code() <= afterLevel) {
				continue;
			}
			var matches = candidates(level, categoryId, subCategoryId, plantId);
			var approver = matches.stream().filter(code -> code != requesterCode).findFirst();
			if (approver.isPresent()) {
				return new Route(List.copyOf(skipped), Optional.of(level), approver.get(), where);
			}
			var label = ApprovalFlow.label(level);
			skipped.add(new Skip(level, matches.isEmpty()
					? "Skipped: no active " + label + " in Login Access" + where + "."
					: "Skipped: the only " + label + " in Login Access" + where
							+ " is the employee who raised this request."));
		}
		return new Route(List.copyOf(skipped), Optional.empty(), null, where);
	}

	/** The levels that have an approver now, in order (for the screen: the last one is final). */
	public List<Integer> activeLevels(long requesterCode, Integer categoryId, Integer subCategoryId) {
		Long plantId;
		try {
			plantId = plantIdOf(requesterPlant(requesterCode));
		} catch (ApiException e) {
			return List.of(); // no plant: the screen falls back to its own rule
		}
		var levels = new ArrayList<Integer>();
		for (var level : ApprovalFlow.CHAIN) {
			if (candidates(level, categoryId, subCategoryId, plantId).stream().anyMatch(c -> c != requesterCode)) {
				levels.add(level.code());
			}
		}
		return levels;
	}

	/** The refusal when no level has an approver (send / re-submit). */
	public static ApiException noApprover(Route route) {
		return new ApiException(HttpStatus.CONFLICT, "No approver (Approver-1, Approver-2 or Approver-3) has been "
				+ "assigned in Login Access" + route.where() + ". Please contact the IT team.");
	}

	private List<Long> candidates(ApprovalLevel level, Integer categoryId, Integer subCategoryId, Long plantId) {
		return access.activeRowsWithRole(level.role().dbName()).stream()
				.filter(a -> a.getEmpCode() != null)
				.filter(a -> categoryId != null && a.getCategoryIds().contains(categoryId.longValue()))
				.filter(a -> subCategoryId != null && a.getSubCategoryIds().contains(subCategoryId.longValue()))
				.filter(a -> plantId != null && a.getPlantIds().contains(plantId))
				.map(LoginAccess::getEmpCode)
				.distinct()
				.toList();
	}

	private Long plantIdOf(Plant plant) {
		return plants.plants(null).stream()
				.filter(p -> p.plantCode() != null && p.plantCode().equalsIgnoreCase(plant.getCode().trim()))
				.map(PlantResponse::plantId)
				.findFirst()
				.orElse(null);
	}

	private Plant requesterPlant(long requesterCode) {
		return employees.findFirstByEmpCode(requesterCode)
				.map(Employee::getPlant)
				.filter(p -> p.getCode() != null && !p.getCode().isBlank())
				.orElseThrow(() -> new ApiException(HttpStatus.CONFLICT,
						"The plant for employee " + requesterCode + " has not been set. Please contact the IT team."));
	}

	private static String trim(String s) {
		return Objects.toString(s, "").trim();
	}
}
