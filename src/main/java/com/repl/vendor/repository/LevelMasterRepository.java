package com.repl.vendor.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.repl.vendor.model.LevelMaster;

public interface LevelMasterRepository extends JpaRepository<LevelMaster, Long> {

	List<LevelMaster> findAllByOrderByLevelAsc();
}
