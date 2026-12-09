package com.repl.vendor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** vas_category_mst — vendor categories (CAPITAL, BOP, CONSUMABLE …). */
@Entity
@Table(name = "vas_category_mst")
public class Category {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;

	@Column(name = "category_name")
	private String name;

	@Column(name = "category_description")
	private String description;

	@Column(name = "status")
	private Integer status;

	@Column(name = "reg_by")
	private String regBy;

	@Column(name = "reg_date")
	private String regDate;

	@Column(name = "reg_time")
	private String regTime;

	public Long getId() { return id; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public Integer getStatus() { return status; }
	public void setStatus(Integer status) { this.status = status; }
	public String getRegBy() { return regBy; }
	public void setRegBy(String regBy) { this.regBy = regBy; }
	public String getRegDate() { return regDate; }
	public void setRegDate(String regDate) { this.regDate = regDate; }
	public String getRegTime() { return regTime; }
	public void setRegTime(String regTime) { this.regTime = regTime; }
}
