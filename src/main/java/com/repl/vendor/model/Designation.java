package com.repl.vendor.model;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** desig_mst â€” read only. */
@Entity
@Immutable
@Table(name = "desig_mst")
public class Designation {

	@Id
	@Column(name = "desig_id")
	private Long id;

	@Column(name = "desig_name")
	private String name;

	protected Designation() {
	}

	public Long getId() { return id; }
	public String getName() { return name; }
}
