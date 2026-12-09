package com.repl.vendor.dto.response;

import com.repl.vendor.model.Employee;
import com.repl.vendor.model.VendorRequest;

/**
 * One row of a request list (my requests, approver lists, reports). Flat, so tables can sort it.
 *   id                internal key — every URL and API call still uses it
 *   vendorAdditionNo  the number shown to users: VACACA26001, or the id for requests sent
 *                     before the format existed
 */
public record VendorRequestSummary(Long id, String vendorAdditionNo, String vendorName, Integer status, Integer existingStatus,
		String regDate, Integer categoryId, String categoryName, Integer subCategoryId, String subCategoryName,
		String supplierType, String gstR1, String gst3B, String vendorCode, String customerCode,
		Long requesterCode, String requesterName, String plantCode, String departmentName) {

	/**
	 * DTO projection, used by the list queries in VendorRequestRepository ("select new ..."): only these
	 * columns are read from the database, not the whole request row. The requester's name, plant and
	 * department are added after with {@link #withRequester}.
	 */
	public VendorRequestSummary(Long id, String vendorAdditionNo, String vendorName, Integer status,
			Integer existingStatus, String regDate, Integer categoryId, String categoryName, Integer subCategoryId,
			String subCategoryName, String supplierType, String gstR1, String gst3B, String vendorCode,
			String customerCode, Long requesterCode) {
		this(id, vendorAdditionNo == null || vendorAdditionNo.isBlank() ? String.valueOf(id) : vendorAdditionNo,
				trim(vendorName), status, existingStatus, regDate, categoryId, trim(categoryName), subCategoryId,
				trim(subCategoryName), supplierType, gstR1, gst3B, vendorCode, customerCode, requesterCode, null, null,
				null);
	}

	/** This row with the requester's name, plant and department filled in (null = not found). */
	public VendorRequestSummary withRequester(RequesterInfo r) {
		return r == null ? this
				: new VendorRequestSummary(id, vendorAdditionNo, vendorName, status, existingStatus, regDate, categoryId,
						categoryName, subCategoryId, subCategoryName, supplierType, gstR1, gst3B, vendorCode,
						customerCode, requesterCode, r.fullName(), r.plantCode(), r.departmentName());
	}

	public static VendorRequestSummary of(VendorRequest v, Employee requester) {
		var category = v.getCategory();
		var sub = v.getSubCategory();
		var plant = requester == null ? null : requester.getPlant();
		var dept = requester == null ? null : requester.getDepartment();
		var number = v.getVendorAdditionNo() == null || v.getVendorAdditionNo().isBlank()
				? String.valueOf(v.getId())
				: v.getVendorAdditionNo();
		return new VendorRequestSummary(v.getId(), number, trim(v.getVendorName()), v.getStatus(), v.getExistingStatus(),
				v.getRegDate(), v.getCategoryId(), category == null ? null : trim(category.getName()),
				v.getSubCategoryId(), sub == null ? null : trim(sub.getName()), v.getSupplierType(), v.getGstR1(),
				v.getGst3B(), v.getVendorCode(), v.getCustomerCode(), v.getRequestedBy(),
				requester == null ? null : requester.fullName(), plant == null ? null : plant.getCode(),
				dept == null ? null : dept.getName());
	}

	private static String trim(String s) {
		return s == null ? null : s.trim();
	}
}
