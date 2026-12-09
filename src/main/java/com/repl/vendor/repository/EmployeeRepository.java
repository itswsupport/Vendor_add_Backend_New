package com.repl.vendor.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.repl.vendor.dto.response.EmployeeSummary;
import com.repl.vendor.dto.response.RequesterInfo;
import com.repl.vendor.model.Employee;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

	/** One employee with department, designation and plant loaded in the same query. */
	@EntityGraph(attributePaths = { "department", "designation", "plant" })
	Optional<Employee> findFirstByEmpCode(Long empCode);

	/**
	 * The employee dropdown as a DTO projection: only emp code + first and last name are read
	 * (no password hash, no other columns).
	 */
	@Query("""
			select new com.repl.vendor.dto.response.EmployeeSummary(e.empCode, e.firstName, e.lastName)
			from Employee e
			where e.status = :status
			order by e.firstName asc, e.lastName asc
			""")
	List<EmployeeSummary> findActiveSummaries(@Param("status") Integer status);

	/** Several employees at once — to put names into lists without one query per row. */
	@EntityGraph(attributePaths = { "department", "designation", "plant" })
	List<Employee> findByEmpCodeIn(Collection<Long> empCodes);

	/**
	 * The requesters of a request list as a DTO projection, in ONE query: emp code, name, plant code
	 * and department name only. An emp code found twice in the master gives two rows; callers keep
	 * the first, as before.
	 */
	@Query("""
			select new com.repl.vendor.dto.response.RequesterInfo(e.empCode, e.firstName, e.lastName, p.code, d.name)
			from Employee e
			left join e.plant p
			left join e.department d
			where e.empCode in :codes
			order by e.id asc
			""")
	List<RequesterInfo> findRequesters(@Param("codes") Collection<Long> codes);
}
