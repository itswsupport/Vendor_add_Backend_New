package com.repl.vendor.model;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** dept_mst â€” read only. */
@Entity
@Immutable
@Table(name = "dept_mst")
public class Department {

	@Id
	@Column(name = "dept_id")
	private Long id;

	@Column(name = "dept_name")
	private String name;

	protected Department() {
	}

	public Long getId() { return id; }
	public String getName() { return name; }
}
