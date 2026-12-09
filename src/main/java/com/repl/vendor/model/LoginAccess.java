package com.repl.vendor.model;

import java.util.Collection;
import java.util.List;

import com.repl.vendor.util.IdList;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * vas_user_role_access — which employee holds which VAS roles, and for what scope.
 * ONE row per employee: giving them another role adds its id to role_id ("1,7").
 * (Older employees may still have one row per role; a role is never in two rows of one employee.)
 *
 *   role_id           "1,7"    comma-separated role ids (vas_role_master.id) — varchar since 2026-12-02
 *
 * Scope columns (added 2026-11-18; null on rows created before then):
 *   company_id        "1,2"    comma-separated company ids  (db_all_master.plant_mst.company_id)
 *                              (varchar since 2026-11-25; was one bigint before)
 *   plant_id          "1,2,3"  comma-separated plant ids    (db_all_master.plant_mst.plant_id)
 *   category_id       "1,2"    comma-separated category ids (vas_category_mst.id)
 *   sub_category_id   "4,5,6"  comma-separated sub category ids (vas_sub_category_mst.id)
 * The lists are read and written through the List<Long> accessors below.
 */
@Entity
@Table(name = "vas_user_role_access")
public class LoginAccess {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;

	@Column(name = "emp_code")
	private Long empCode;

	/** "1,7" — the roles (vas_role_master.id) this employee holds; varchar since 2026-12-02. */
	@Column(name = "role_id")
	private String roleIdList;

	@Column(name = "company_id")
	private String companyIdList;

	@Column(name = "plant_id")
	private String plantIdList;

	@Column(name = "category_id")
	private String categoryIdList;

	@Column(name = "sub_category_id")
	private String subCategoryIdList;

	@Column(name = "status")
	private Integer status;

	@Column(name = "reg_by")
	private String regBy;

	@Column(name = "reg_date")
	private String regDate;

	@Column(name = "reg_time")
	private String regTime;

	public List<Long> getCompanyIds() { return IdList.parse(companyIdList); }
	public void setCompanyIds(Collection<Long> ids) { this.companyIdList = IdList.join(ids); }
	public List<Long> getPlantIds() { return IdList.parse(plantIdList); }
	public void setPlantIds(Collection<Long> ids) { this.plantIdList = IdList.join(ids); }
	public List<Long> getCategoryIds() { return IdList.parse(categoryIdList); }
	public void setCategoryIds(Collection<Long> ids) { this.categoryIdList = IdList.join(ids); }
	public List<Long> getSubCategoryIds() { return IdList.parse(subCategoryIdList); }
	public void setSubCategoryIds(Collection<Long> ids) { this.subCategoryIdList = IdList.join(ids); }

	public Long getId() { return id; }
	public Long getEmpCode() { return empCode; }
	public void setEmpCode(Long empCode) { this.empCode = empCode; }
	public List<Long> getRoleIds() { return IdList.parse(roleIdList); }
	public void setRoleIds(Collection<Long> ids) { this.roleIdList = IdList.join(ids); }
	public Integer getStatus() { return status; }
	public void setStatus(Integer status) { this.status = status; }
	public String getRegBy() { return regBy; }
	public void setRegBy(String regBy) { this.regBy = regBy; }
	public String getRegDate() { return regDate; }
	public void setRegDate(String regDate) { this.regDate = regDate; }
	public String getRegTime() { return regTime; }
	public void setRegTime(String regTime) { this.regTime = regTime; }
}
