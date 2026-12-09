package com.repl.vendor.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.repl.vendor.model.SubCategory;

public interface SubCategoryRepository extends JpaRepository<SubCategory, Long> {

	@EntityGraph(attributePaths = "category")
	List<SubCategory> findAllByOrderByNameAsc();

	@EntityGraph(attributePaths = "category")
	List<SubCategory> findByCategoryIdOrderByNameAsc(Long categoryId);
}
