package com.repl.vendor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** vas_role_master — ADMIN, EMPLOYEE, CATEGOEY-HEAD, HIGHER-AUTHORITY, BUDGET-CONTROLLER, MD … */
@Entity
@Table(name = "vas_role_master")
public class Role {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;

	@Column(name = "role")
	private String name;

	@Column(name = "role_description")
	private String description;

	@Column(name = "role_status")
	private Integer status;

	public Long getId() { return id; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public Integer getStatus() { return status; }
	public void setStatus(Integer status) { this.status = status; }
}
