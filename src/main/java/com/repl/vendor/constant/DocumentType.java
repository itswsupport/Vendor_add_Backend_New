package com.repl.vendor.constant;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;

import com.repl.vendor.model.VendorRequest;

/**
 * The 11 attachments of a vendor request.
 *
 * {@code key} is the multipart part name the frontend sends and the key in the response's
 * "documents" object. Each constant knows which column of {@link VendorRequest} it lives in,
 * and when it applies / is required, so upload, validation, download and the response are all
 * driven by this one list.
 */
public enum DocumentType {

	COMPANY_REGISTRATION("companyRegistration", "Company Registration Certificate", Rule.ALWAYS, true,
			VendorRequest::getCompanyRegistration, VendorRequest::setCompanyRegistration),
	PAN_CARD("panCard", "Copy of PAN Number", Rule.ALWAYS, true,
			VendorRequest::getPanCard, VendorRequest::setPanCard),
	AADHAAR_CARD("aadhaarCard", "Copy of Aadhaar Number", Rule.ALWAYS, true,
			VendorRequest::getAadhaarCard, VendorRequest::setAadhaarCard),
	TURNOVER_LETTER("turnoverLetter", "Turnover Declaration Letter", Rule.ALWAYS, true,
			VendorRequest::getTurnoverLetter, VendorRequest::setTurnoverLetter),
	CANCELLED_CHEQUE("cancelledCheque", "Copy of Cancelled Cheque", Rule.ALWAYS, true,
			VendorRequest::getCancelledCheque, VendorRequest::setCancelledCheque),
	REGISTRATION_FORM("registrationForm", "Vendor Registration Form", Rule.ALWAYS, true,
			VendorRequest::getRegistrationForm, VendorRequest::setRegistrationForm),
	GST_REGISTRATION("gstRegistration", "Copy of GST Registration", Rule.GST_YES, false,
			VendorRequest::getGstRegistration, VendorRequest::setGstRegistration),
	GSTR1_GSTR3B("gstr1Gstr3b", "Filing Details of GSTR-1 / GSTR-3B", Rule.GST_YES, true,
			VendorRequest::getGstr1Gstr3b, VendorRequest::setGstr1Gstr3b),
	NON_GST_DECLARATION("nonGstDeclaration", "Declaration of Non GST Registration", Rule.GST_NO, true,
			VendorRequest::getNonGstDeclaration, VendorRequest::setNonGstDeclaration),
	AUDIT_FORM_ONE("auditFormOne", "Vendor Audit File 1", Rule.AUDIT, true,
			VendorRequest::getAuditFormOne, VendorRequest::setAuditFormOne),
	AUDIT_FORM_TWO("auditFormTwo", "Vendor Audit File 2", Rule.AUDIT, true,
			VendorRequest::getAuditFormTwo, VendorRequest::setAuditFormTwo);

	/** What the column holds when nothing is attached (existing rows use this string). */
	public static final String NONE = "Null";

	/** The category whose requests also need the two vendor audit files (as in the old JSP). */
	public static final int AUDIT_CATEGORY_ID = 2;

	/** When an attachment belongs on a request. */
	public enum Rule { ALWAYS, GST_YES, GST_NO, AUDIT }

	private final String key;
	private final String label;
	private final Rule rule;
	private final boolean required;
	private final Function<VendorRequest, String> getter;
	private final BiConsumer<VendorRequest, String> setter;

	DocumentType(String key, String label, Rule rule, boolean required, Function<VendorRequest, String> getter,
			BiConsumer<VendorRequest, String> setter) {
		this.key = key;
		this.label = label;
		this.rule = rule;
		this.required = required;
		this.getter = getter;
		this.setter = setter;
	}

	public String key() {
		return key;
	}

	public String label() {
		return label;
	}

	/** Does this attachment belong on a request with this GST choice and category? */
	public boolean appliesTo(boolean gstApplicable, Integer categoryId) {
		return switch (rule) {
			case ALWAYS -> true;
			case GST_YES -> gstApplicable;
			case GST_NO -> !gstApplicable;
			case AUDIT -> categoryId != null && categoryId == AUDIT_CATEGORY_ID;
		};
	}

	/** Must a request with this GST choice and category carry this attachment? */
	public boolean requiredFor(boolean gstApplicable, Integer categoryId) {
		return required && appliesTo(gstApplicable, categoryId);
	}

	/** The stored path, or empty when nothing is attached. */
	public Optional<String> storedPath(VendorRequest request) {
		return Optional.ofNullable(getter.apply(request))
				.filter(p -> !p.isBlank() && !NONE.equalsIgnoreCase(p));
	}

	public boolean isAttached(VendorRequest request) {
		return storedPath(request).isPresent();
	}

	/** The file name only (what the API exposes), or null. */
	public String fileName(VendorRequest request) {
		return storedPath(request).map(p -> p.replaceAll("^.*[\\\\/]", "")).orElse(null);
	}

	public void store(VendorRequest request, String path) {
		setter.accept(request, path);
	}

	public void clear(VendorRequest request) {
		setter.accept(request, NONE);
	}

	public static Optional<DocumentType> byKey(String key) {
		return Arrays.stream(values()).filter(d -> d.key.equals(key)).findFirst();
	}
}
