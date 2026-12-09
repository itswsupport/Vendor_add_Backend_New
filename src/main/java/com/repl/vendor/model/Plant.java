package com.repl.vendor.model;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** plant_mst â€” read only. */
@Entity
@Immutable
@Table(name = "plant_mst")
public class Plant {

	@Id
	@Column(name = "plant_id")
	private Long id;

	@Column(name = "plant_code")
	private String code;

	@Column(name = "plant_name")
	private String name;

	protected Plant() {
	}

	public Long getId() { return id; }
	public String getCode() { return code; }
	public String getName() { return name; }
}
