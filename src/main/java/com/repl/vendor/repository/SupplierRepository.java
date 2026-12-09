package com.repl.vendor.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.repl.vendor.model.Supplier;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

	/** The supplier already saved with this vendor code (an approved vendor edited later). */
	Optional<Supplier> findFirstByVendorCodeOrderByIdDesc(String vendorCode);}
