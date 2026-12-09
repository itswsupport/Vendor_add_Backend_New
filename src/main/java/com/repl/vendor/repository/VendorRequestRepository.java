package com.repl.vendor.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.repl.vendor.dto.response.VendorRequestSummary;
import com.repl.vendor.model.VendorRequest;

public interface VendorRequestRepository extends JpaRepository<VendorRequest, Long>, JpaSpecificationExecutor<VendorRequest> {

	@EntityGraph(attributePaths = { "category", "subCategory" })
	Optional<VendorRequest> findWithCategoryById(Long id);

	/** Another request that already holds this vendor code (duplicate check on final approval). */
	Optional<VendorRequest> findFirstByVendorCodeAndIdNot(String vendorCode, Long id);

	/** Another request that already holds this customer code (duplicate check on final approval). */
	Optional<VendorRequest> findFirstByCustomerCodeAndIdNot(String customerCode, Long id);

	/**
	 * DTO projection for every request list: only the columns a list row shows are read (not the 31
	 * columns of the request), category and sub category names joined in the same query. The
	 * requester's name / plant / department are added by the service (EmployeeRepository.findRequesters).
	 */
	String SUMMARY = """
			new com.repl.vendor.dto.response.VendorRequestSummary(v.id, v.vendorAdditionNo, v.vendorName,
				v.status, v.existingStatus, v.regDate, v.categoryId, c.name, v.subCategoryId, s.name,
				v.supplierType, v.gstR1, v.gst3B, v.vendorCode, v.customerCode, v.requestedBy)
			""";

	/** One employee's own requests in a status (0 pending, 1 approved, 2 rejected). */
	@Query("select " + SUMMARY + """
			from VendorRequest v
			left join v.category c
			left join v.subCategory s
			where v.requestedBy = :empCode and v.status = :status
			order by v.id desc
			""")
	List<VendorRequestSummary> findMySummaries(@Param("empCode") Long empCode, @Param("status") Integer status);

	/**
	 * Every Vendor Addition No. starting with this text ("VA26CA"). The caller takes the highest
	 * serial — see VendorAdditionNumbers.
	 */
	@Query("select v.vendorAdditionNo from VendorRequest v where v.vendorAdditionNo like concat(:start, '%')")
	List<String> findAdditionNumbersStartingWith(@Param("start") String start);

	/** Requests on which an approver has a step at a level with the given action (DTO projection). */
	@Query("select " + SUMMARY + """
			from VendorRequest v
			left join v.category c
			left join v.subCategory s
			where exists (select 1 from ApprovalAction a where a.requestId = v.id
			              and a.approverCode = :approver and a.level = :level and a.action = :action)
			order by v.id desc
			""")
	List<VendorRequestSummary> findSummariesForApprover(@Param("approver") Long approver,
			@Param("level") Integer level, @Param("action") Integer action);

	/** Requests an approver rejected and that are still rejected (DTO projection). */
	@Query("select " + SUMMARY + """
			from VendorRequest v
			left join v.category c
			left join v.subCategory s
			where v.status = 2
			  and exists (select 1 from ApprovalAction a where a.requestId = v.id
			              and a.approverCode = :approver and a.level = :level and a.action = 2)
			order by v.id desc
			""")
	List<VendorRequestSummary> findRejectedSummaries(@Param("approver") Long approver, @Param("level") Integer level);

	/**
	 * Vendor Reports (old VendorActionDao.getReportsList). Every filter is optional (null = all):
	 *   status    vendor_status
	 *   category  vendor_category
	 *   gstR1     vendor_gstr1 — exact text, e.g. "November,2025" (the old page's "From Date")
	 *   gst3B     vendor_gst3b — exact text (the old page's "To Date")
	 * The sub category is an inner join, as in the old query, so a request without one is left out.
	 */
	@Query("select " + SUMMARY + """
			from VendorRequest v
			left join v.category c
			join v.subCategory s
			where (:status is null or v.status = :status)
			  and (:category is null or v.categoryId = :category)
			  and (:gstR1 is null or v.gstR1 = :gstR1)
			  and (:gst3B is null or v.gst3B = :gst3B)
			order by v.id desc
			""")
	List<VendorRequestSummary> findReportSummaries(@Param("status") Integer status, @Param("category") Integer category,
			@Param("gstR1") String gstR1, @Param("gst3B") String gst3B);

	/** Existing-vendor update requests on which an approver has a step with the given action. */
	@Query("""
			select distinct v from VendorRequest v
			join ExistingVendorAction a on a.requestId = v.id
			left join fetch v.category
			left join fetch v.subCategory
			where a.approverCode = :approver and a.level = :level and a.action = :action
			order by v.id desc
			""")
	List<VendorRequest> findExistingForApprover(@Param("approver") Long approver, @Param("level") Integer level,
			@Param("action") Integer action);
}
