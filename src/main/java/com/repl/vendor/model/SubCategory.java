package com.repl.vendor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** vas_sub_category_mst — sub categories, each under one category. */
@Entity
@Table(name = "vas_sub_category_mst")
public class SubCategory {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;

	@Column(name = "category_id")
	private Long categoryId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "category_id", insertable = false, updatable = false)
	private Category category;

	@Column(name = "sub_category_name")
	private String name;

	@Column(name = "status")
	private Integer status;

	@Column(name = "reg_by")
	private String regBy;

	@Column(name = "reg_date")
	private String regDate;

	@Column(name = "reg_time")
	private String regTime;

	public Long getId() { return id; }
	public Long getCategoryId() { return categoryId; }
	public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
	public Category getCategory() { return category; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public Integer getStatus() { return status; }
	public void setStatus(Integer status) { this.status = status; }
	public String getRegBy() { return regBy; }
	public void setRegBy(String regBy) { this.regBy = regBy; }
	public String getRegDate() { return regDate; }
	public void setRegDate(String regDate) { this.regDate = regDate; }
	public String getRegTime() { return regTime; }
	public void setRegTime(String regTime) { this.regTime = regTime; }
}
