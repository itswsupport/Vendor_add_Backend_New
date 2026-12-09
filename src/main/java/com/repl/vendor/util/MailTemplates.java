package com.repl.vendor.util;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.web.util.HtmlUtils;

import com.repl.vendor.model.Employee;
import com.repl.vendor.model.VendorRequest;

/**
 * The HTML of every VAS email — the same wording and table the old application sent.
 * User-entered values are HTML-escaped.
 */
public final class MailTemplates {

	private MailTemplates() {
	}

	/** One label / value line of the details table. */
	public record Row(String label, Object value) {
	}

	private static final String PAGE = """
			Dear Sir/Ma'am,<br>
			%s<br><br>
			<table style='border:none;'>
			<tr style='text-align:left;'><th colspan='2'><u><b>Request Details</b></u></th></tr>
			%s
			</table><br>
			For details, kindly visit your portal: %s<br><br>
			<b>Best regards,</b><br>%s<br>
			""";

	/**
	 * @param introHtml   the opening sentence (already safe HTML — build it with {@link #esc})
	 * @param rows        the details table
	 * @param portalLink  the portal address shown under the table
	 * @param signature   who the mail is from (the person's name only)
	 */
	public static String page(String introHtml, List<Row> rows, String portalLink, String signature) {
		String table = rows.stream()
				.map(r -> "<tr><td><b>%s:</b></td><td>%s</td></tr>".formatted(r.label(), esc(r.value())))
				.collect(Collectors.joining("\n"));
		return PAGE.formatted(introHtml, table, esc(portalLink), esc(signature));
	}

	/** "First Last" of a person for every sentence, subject and signature; the code if unknown. */
	public static String personName(Employee e, Long code) {
		return e == null ? "Employee " + code : e.fullName();
	}

	/**
	 * The rows every mail starts with: request no., employee, department, plant, supplier.
	 * extra rows go after the requirement.
	 */
	public static List<Row> requestRows(VendorRequest v, Employee requester, Row... extra) {
		var rows = new ArrayList<Row>();
		// The number the screens show (VA26CA001); old rows without one fall back to the id.
		var number = v.getVendorAdditionNo() == null || v.getVendorAdditionNo().isBlank() ? String.valueOf(v.getId())
				: v.getVendorAdditionNo();
		rows.add(new Row("Vendor Addition No.", number));
		rows.add(new Row("Employee Name", requester == null ? "" : requester.fullName()));
		rows.add(new Row("Employee Department",
				requester == null || requester.getDepartment() == null ? "" : requester.getDepartment().getName()));
		rows.add(new Row("Employee Plant",
				requester == null || requester.getPlant() == null ? "" : requester.getPlant().getCode()));
		rows.add(new Row("Supplier Name", v.getVendorName()));
		rows.add(new Row("Supplier Type", v.getSupplierType()));
		rows.add(new Row("Requirement", v.getRemark()));
		rows.addAll(List.of(extra));
		return rows;
	}

	public static String esc(Object value) {
		return value == null ? "" : HtmlUtils.htmlEscape(String.valueOf(value).trim());
	}
}
