package com.repl.vendor.service.impl;

import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.repl.vendor.repository.VendorRequestRepository;

/**
 * Builds the Vendor Addition No. given to a new request (since 2026-12-02):
 *
 *   VA + financial year (2 digits) + 2 letters of the category + serial (3 digits)
 *
 *   CAPITAL, Dec 2026 (FY 2026-27), 1st CAPITAL request   -> VA26CA001
 *   CAPITAL, Mar 2027 (FY 2026-27), 2nd CAPITAL request   -> VA26CA002
 *   BOP,     Mar 2027 (FY 2026-27), 1st BOP request       -> VA26BO001
 *   CAPITAL, Apr 2027 (FY 2027-28), 1st CAPITAL request   -> VA27CA001
 *
 * - Financial year: April to March, named by the year it starts in. 1 April changes 26 -> 27.
 * - Letters: the first two letters of the category name (spaces, digits and signs skipped),
 *   upper case. The sub category is not part of the number.
 * - Serial: counted per category letters and financial year, restarting at 001 every 1 April.
 *   It is the highest serial already given with the same "VA26CA" start, plus one (never a row
 *   count, so a deleted request cannot cause a duplicate). Two categories with the same first two
 *   letters share one count, so their numbers can never clash. 3 digits, 4 after 999.
 * - Numbers given before 2026-12-02 (old style, VACACA26001) are kept as they are and do not
 *   affect the new count.
 *
 * The number is given once, when the request is sent; a re-submit keeps it. The column has a
 * unique key, so two requests sent at the same instant can never both get the same number.
 */
@Component
public class VendorAdditionNumbers {

	static final String PREFIX = "VA";

	private final VendorRequestRepository requests;

	public VendorAdditionNumbers(VendorRequestRepository requests) {
		this.requests = requests;
	}

	/**
	 * The next number for a request in this category.
	 *
	 * @param regDate the request's date, "yyyy-MM-dd" — its financial year is the one in the number
	 */
	public synchronized String next(String categoryName, String regDate) {
		var start = PREFIX + financialYear(regDate) + letters(categoryName); // "VA26CA"
		var serial = Pattern.compile("^" + Pattern.quote(start) + "(\\d{3,})$");
		long highest = requests.findAdditionNumbersStartingWith(start).stream()
				.map(n -> serial.matcher(n.trim()))
				.filter(java.util.regex.Matcher::matches)
				.mapToLong(m -> Long.parseLong(m.group(1)))
				.max()
				.orElse(0);
		return start + String.format("%03d", highest + 1);
	}

	/** "2026-12-02" -> "26" (FY 2026-27); "2027-03-31" -> "26"; "2027-04-01" -> "27". */
	static String financialYear(String regDate) {
		int year = Integer.parseInt(regDate.substring(0, 4));
		int month = Integer.parseInt(regDate.substring(5, 7));
		int fyStart = month >= 4 ? year : year - 1;
		return String.format("%02d", fyStart % 100);
	}

	/** The first two letters of a name, upper case ("RAW Material" -> "RA", "OSP" -> "OS"). */
	static String letters(String name) {
		if (name == null) {
			return "";
		}
		var onlyLetters = name.replaceAll("[^A-Za-z]", "").toUpperCase(Locale.ROOT);
		return onlyLetters.length() <= 2 ? onlyLetters : onlyLetters.substring(0, 2);
	}
}
