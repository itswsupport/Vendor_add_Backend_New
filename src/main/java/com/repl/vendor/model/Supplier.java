package com.repl.vendor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * pts_supplier_mst — the supplier master. A row is added when the budget controller gives
 * final approval to a request whose supplier type is VENDOR or BOTH.
 */
@Entity
@Table(name = "pts_supplier_mst")
public class Supplier {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;

	@Column(name = "supplier_name")
	private String supplierName;

	@Column(name = "vendor_code")
	private String vendorCode;

	@Column(name = "status")
	private Long status;

	@Column(name = "reg_date")
	private String regDate;

	@Column(name = "reg_time")
	private String regTime;

	@Column(name = "supplier_regby")
	private Long regBy;

	protected Supplier() {
	}

	public Supplier(String supplierName, String vendorCode, String regDate, String regTime, Long regBy) {
		this.supplierName = supplierName;
		this.vendorCode = vendorCode;
		this.status = 1L;
		this.regDate = regDate;
		this.regTime = regTime;
		this.regBy = regBy;
	}

	public Long getId() { return id; }
	public String getSupplierName() { return supplierName; }
	public String getVendorCode() { return vendorCode; }
	public Long getStatus() { return status; }
	public String getRegDate() { return regDate; }
	public String getRegTime() { return regTime; }
	public Long getRegBy() { return regBy; }

	/** An approved vendor edited later: its supplier row takes the new name. */
	public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
}
