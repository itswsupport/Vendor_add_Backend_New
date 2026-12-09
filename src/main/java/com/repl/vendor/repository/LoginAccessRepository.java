package com.repl.vendor.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.repl.vendor.model.LoginAccess;

/**
 * vas_user_role_access. role_id is a comma list ("1,7") since 2026-12-02, so the roles in it are
 * matched in Java (see LoginAccessRoles), not joined in SQL.
 */
public interface LoginAccessRepository extends JpaRepository<LoginAccess, Long> {

	List<LoginAccess> findAllByOrderByIdAsc();

	/** Every row of one employee, oldest first. */
	List<LoginAccess> findByEmpCodeOrderByIdAsc(Long empCode);

	/** Active rows (a null status counts as active: old rows), oldest first. */
	@Query("""
			select a from LoginAccess a
			where a.status is null or a.status <> :inactive
			order by a.id
			""")
	List<LoginAccess> findActive(@Param("inactive") Integer inactive);
}
