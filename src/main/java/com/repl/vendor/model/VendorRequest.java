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

/**
 * vas_vendor_request — one vendor addition request.
 *
 * Attachment columns hold the stored path ("/upload/vendor/{id}/{file}") or the literal
 * string "Null" when nothing was attached — the convention existing rows already use, so it
 * is kept. Use {@link com.repl.vendor.constant.DocumentType} to read and write them.
 */
@Entity
@Table(name = "vas_vendor_request")
public class VendorRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;

	@Column(name = "vendor_name")
	private String vendorName;

	@Column(name = "vendor_email")
	private String vendorEmail;

	@Column(name = "vendor_category")
	private Integer categoryId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "vendor_category", insertable = false, updatable = false)
	private Category category;

	@Column(name = "vendor_subcategory")
	private Integer subCategoryId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "vendor_subcategory", insertable = false, updatable = false)
	private SubCategory subCategory;

	/** 0 pending, 1 approved, 2 rejected. */
	@Column(name = "vendor_status")
	private Integer status;

	/** "YES" / "NO". */
	@Column(name = "gst_applicable")
	private String gstApplicable;

	/** "VENDOR" / "CUSTOMER CODE" / "BOTH". */
	@Column(name = "supplier_type")
	private String supplierType;

	/** GSTR-1 filing month, e.g. "November,2026". */
	@Column(name = "vendor_gstr1")
	private String gstR1;

	/** GSTR-3B filing month, e.g. "November,2026". */
	@Column(name = "vendor_gst3b")
	private String gst3B;

	@Column(name = "vendor_remark")
	private String remark;

	@Column(name = "vendor_regdate")
	private String regDate;

	@Column(name = "vendor_regtime")
	private String regTime;

	/** emp_code of the employee who raised the request. */
	@Column(name = "vendor_regby")
	private Long requestedBy;

	// --- attachments -----------------------------------------------------------------------
	@Column(name = "cmp_registration_msme")
	private String companyRegistration;

	@Column(name = "vendor_pan_no")
	private String panCard;

	@Column(name = "vendor_aadhaar_no")
	private String aadhaarCard;

	@Column(name = "turnover_declearation_letter")
	private String turnoverLetter;

	@Column(name = "vendor_cancelled_cheque")
	private String cancelledCheque;

	@Column(name = "vendor_registration_form")
	private String registrationForm;

	@Column(name = "gst_registration_form")
	private String gstRegistration;

	@Column(name = "vendor_gstr1_gstr3b")
	private String gstr1Gstr3b;

	@Column(name = "vendor_non_gst")
	private String nonGstDeclaration;

	@Column(name = "gst_audit_form")
	private String auditFormOne;

	@Column(name = "gst_audit_form_two")
	private String auditFormTwo;

	// --- set by the budget controller on final approval -----------------------------------
	@Column(name = "vendor_code")
	private String vendorCode;

	@Column(name = "customer_code")
	private String customerCode;

	@Column(name = "update_vendor_date")
	private String updateVendorDate;

	// --- existing-vendor update request ---------------------------------------------------
	@Column(name = "vendor_exiting_comment")
	private String existingComment;

	/** 0 pending, 1 approved, 2 rejected (for the existing-vendor update flow). */
	@Column(name = "vendor_exiting_status")
	private Integer existingStatus;

	/**
	 * The Vendor Addition No. shown to users, e.g. VACACA26001 (see VendorAdditionNumbers).
	 * Given once when the request is sent and kept on re-submit; null on requests sent before
	 * 2026-11-27, which keep showing their id.
	 */
	@Column(name = "vendor_addition_no", length = 30, unique = true)
	private String vendorAdditionNo;

	public String getVendorAdditionNo() { return vendorAdditionNo; }
	public void setVendorAdditionNo(String vendorAdditionNo) { this.vendorAdditionNo = vendorAdditionNo; }
	public Long getId() { return id; }
	public String getVendorName() { return vendorName; }
	public void setVendorName(String vendorName) { this.vendorName = vendorName; }
	public String getVendorEmail() { return vendorEmail; }
	public void setVendorEmail(String vendorEmail) { this.vendorEmail = vendorEmail; }
	public Integer getCategoryId() { return categoryId; }
	public void setCategoryId(Integer categoryId) { this.categoryId = categoryId; }
	public Category getCategory() { return category; }
	public Integer getSubCategoryId() { return subCategoryId; }
	public void setSubCategoryId(Integer subCategoryId) { this.subCategoryId = subCategoryId; }
	public SubCategory getSubCategory() { return subCategory; }
	public Integer getStatus() { return status; }
	public void setStatus(Integer status) { this.status = status; }
	public String getGstApplicable() { return gstApplicable; }
	public void setGstApplicable(String gstApplicable) { this.gstApplicable = gstApplicable; }
	public String getSupplierType() { return supplierType; }
	public void setSupplierType(String supplierType) { this.supplierType = supplierType; }
	public String getGstR1() { return gstR1; }
	public void setGstR1(String gstR1) { this.gstR1 = gstR1; }
	public String getGst3B() { return gst3B; }
	public void setGst3B(String gst3B) { this.gst3B = gst3B; }
	public String getRemark() { return remark; }
	public void setRemark(String remark) { this.remark = remark; }
	public String getRegDate() { return regDate; }
	public void setRegDate(String regDate) { this.regDate = regDate; }
	public String getRegTime() { return regTime; }
	public void setRegTime(String regTime) { this.regTime = regTime; }
	public Long getRequestedBy() { return requestedBy; }
	public void setRequestedBy(Long requestedBy) { this.requestedBy = requestedBy; }
	public String getCompanyRegistration() { return companyRegistration; }
	public void setCompanyRegistration(String v) { this.companyRegistration = v; }
	public String getPanCard() { return panCard; }
	public void setPanCard(String v) { this.panCard = v; }
	public String getAadhaarCard() { return aadhaarCard; }
	public void setAadhaarCard(String v) { this.aadhaarCard = v; }
	public String getTurnoverLetter() { return turnoverLetter; }
	public void setTurnoverLetter(String v) { this.turnoverLetter = v; }
	public String getCancelledCheque() { return cancelledCheque; }
	public void setCancelledCheque(String v) { this.cancelledCheque = v; }
	public String getRegistrationForm() { return registrationForm; }
	public void setRegistrationForm(String v) { this.registrationForm = v; }
	public String getGstRegistration() { return gstRegistration; }
	public void setGstRegistration(String v) { this.gstRegistration = v; }
	public String getGstr1Gstr3b() { return gstr1Gstr3b; }
	public void setGstr1Gstr3b(String v) { this.gstr1Gstr3b = v; }
	public String getNonGstDeclaration() { return nonGstDeclaration; }
	public void setNonGstDeclaration(String v) { this.nonGstDeclaration = v; }
	public String getAuditFormOne() { return auditFormOne; }
	public void setAuditFormOne(String v) { this.auditFormOne = v; }
	public String getAuditFormTwo() { return auditFormTwo; }
	public void setAuditFormTwo(String v) { this.auditFormTwo = v; }
	public String getVendorCode() { return vendorCode; }
	public void setVendorCode(String vendorCode) { this.vendorCode = vendorCode; }
	public String getCustomerCode() { return customerCode; }
	public void setCustomerCode(String customerCode) { this.customerCode = customerCode; }
	public String getUpdateVendorDate() { return updateVendorDate; }
	public void setUpdateVendorDate(String updateVendorDate) { this.updateVendorDate = updateVendorDate; }
	public String getExistingComment() { return existingComment; }
	public void setExistingComment(String existingComment) { this.existingComment = existingComment; }
	public Integer getExistingStatus() { return existingStatus; }
	public void setExistingStatus(Integer existingStatus) { this.existingStatus = existingStatus; }
}
