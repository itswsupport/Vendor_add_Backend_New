package com.repl.vendor.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.repl.vendor.model.Role;

public interface RoleRepository extends JpaRepository<Role, Long> {

	List<Role> findAllByOrderByIdAsc();
}
