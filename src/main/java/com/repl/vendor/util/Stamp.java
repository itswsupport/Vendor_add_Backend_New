package com.repl.vendor.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * The date / time strings stored in the reg_date, reg_time and approval_action_* columns.
 * Same format the old application wrote, so old and new rows read alike:
 * date "yyyy-MM-dd", time "hh:mm a" (e.g. 2026-11-18 / 03:07 PM).
 *
 * Stamped on the server â€” the client's clock is not trusted.
 */
public record Stamp(String date, String time) {

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

	public static Stamp now() {
		var now = LocalDateTime.now();
		return new Stamp(now.format(DATE), now.format(TIME));
	}
}
