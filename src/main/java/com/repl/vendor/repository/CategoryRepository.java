package com.repl.vendor.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.repl.vendor.model.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

	List<Category> findAllByOrderByNameAsc();
}
