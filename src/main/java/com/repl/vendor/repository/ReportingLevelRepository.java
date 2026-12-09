package com.repl.vendor.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.repl.vendor.model.ReportingLevel;

public interface ReportingLevelRepository extends JpaRepository<ReportingLevel, Long> {

	List<ReportingLevel> findAllByOrderByLevelAscCategoryNameAsc();

	/**
	 * The approvers for a category at a level. Compared trimmed and case-insensitive: some
	 * category names in the database carry a trailing space ("Finance ").
	 */
	@Query("""
			select r from ReportingLevel r
			where lower(trim(r.categoryName)) = lower(trim(:categoryName)) and r.level = :level
			order by r.id
			""")
	List<ReportingLevel> findByCategoryAndLevel(@Param("categoryName") String categoryName, @Param("level") int level);

	/** For levels that are not per category (the budget controller). */
	List<ReportingLevel> findByLevelOrderByIdAsc(Integer level);
}
