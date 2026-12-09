package com.repl.vendor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * vas_reporting_level_mst — who approves at which level, per category.
 *
 *   authority_name   the approver's emp_code (despite the column name)
 *   category_name    the category NAME, not its id (levels 1 and 3 are per category;
 *                    level 4, the budget controller, is looked up by level alone)
 */
@Entity
@Table(name = "vas_reporting_level_mst")
public class ReportingLevel {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;

	@Column(name = "authority_name")
	private Long authorityEmpCode;

	@Column(name = "reporting_level")
	private Integer level;

	@Column(name = "category_name")
	private String categoryName;

	@Column(name = "level_description")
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
	public Long getAuthorityEmpCode() { return authorityEmpCode; }
	public void setAuthorityEmpCode(Long authorityEmpCode) { this.authorityEmpCode = authorityEmpCode; }
	public Integer getLevel() { return level; }
	public void setLevel(Integer level) { this.level = level; }
	public String getCategoryName() { return categoryName; }
	public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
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
