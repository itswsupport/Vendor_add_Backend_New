package com.repl.vendor.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.repl.vendor.model.ApprovalAction;

public interface ApprovalActionRepository extends JpaRepository<ApprovalAction, Long> {

	List<ApprovalAction> findByRequestIdOrderByIdAsc(Long requestId);

	/** The approver's open (or last) step on a request at a level. */
	Optional<ApprovalAction> findFirstByRequestIdAndApproverCodeAndLevelAndActionOrderByIdDesc(Long requestId,
			Long approverCode, Integer level, Integer action);

	/** The most recent step with a given action — used to find who rejected a request. */
	Optional<ApprovalAction> findFirstByRequestIdAndActionOrderByIdDesc(Long requestId, Integer action);

	boolean existsByRequestIdAndApproverCodeAndAction(Long requestId, Long approverCode, Integer action);

	/** Any step of the request with this action (e.g. a pending step is already open). */
	boolean existsByRequestIdAndAction(Long requestId, Integer action);

	/** Same, ignoring one level (used to ignore the employee's own level-0 row). */
	boolean existsByRequestIdAndActionAndLevelNot(Long requestId, Integer action, Integer level);

	/**
	 * When an approver approves, their earlier rejections of the same request at the same level
	 * are marked 3 (superseded) so they stop showing in that approver's rejected list.
	 */
	@Modifying
	@Query("""
			update ApprovalAction a set a.action = 3
			where a.requestId = :requestId and a.approverCode = :approver and a.level = :level and a.action = 2
			""")
	int supersedeRejections(@Param("requestId") Long requestId, @Param("approver") Long approver,
			@Param("level") Integer level);
}
