package com.repl.vendor.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.repl.vendor.model.ExistingVendorAction;

public interface ExistingVendorActionRepository extends JpaRepository<ExistingVendorAction, Long> {

	List<ExistingVendorAction> findByRequestIdOrderByIdAsc(Long requestId);

	Optional<ExistingVendorAction> findFirstByRequestIdAndApproverCodeAndLevelAndActionOrderByIdDesc(Long requestId,
			Long approverCode, Integer level, Integer action);

	boolean existsByRequestIdAndAction(Long requestId, Integer action);
}
