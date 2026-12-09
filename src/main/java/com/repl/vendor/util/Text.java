package com.repl.vendor.util;

/** Small string helpers used across services. */
public final class Text {

	private Text() {
	}

	/** Trimmed, case-insensitive equality — how names are compared for duplicates. */
	public static boolean same(String a, String b) {
		return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
	}

	public static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}

	/** The trimmed value, or the fallback when blank. */
	public static String orElse(String value, String fallback) {
		return isBlank(value) ? fallback : value.trim();
	}

	/** The trimmed value, or null when blank. */
	public static String trimToNull(String value) {
		return isBlank(value) ? null : value.trim();
	}
}
