package com.repl.vendor.util;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Comma-separated id lists, as stored in vas_user_role_access.plant_id / category_id /
 * sub_category_id ("1,2,3").
 */
public final class IdList {

	private IdList() {
	}

	/** "1, 2,3" -> [1, 2, 3]; null / blank -> []. Anything that is not a number is ignored. */
	public static List<Long> parse(String csv) {
		if (csv == null || csv.isBlank()) {
			return List.of();
		}
		return Arrays.stream(csv.split(","))
				.map(String::trim)
				.filter(s -> s.matches("\\d+"))
				.map(Long::valueOf)
				.distinct()
				.toList();
	}

	/** [1, 2, 3] -> "1,2,3" (duplicates removed, order kept); empty -> null. */
	public static String join(Collection<Long> ids) {
		if (ids == null || ids.isEmpty()) {
			return null;
		}
		var distinct = new LinkedHashSet<>(ids);
		distinct.remove(null);
		return distinct.isEmpty() ? null
				: distinct.stream().map(String::valueOf).collect(Collectors.joining(","));
	}

	/** The same ids, ignoring order. */
	public static boolean sameSet(Collection<Long> a, Collection<Long> b) {
		return Objects.equals(new LinkedHashSet<>(a == null ? List.of() : a),
				new LinkedHashSet<>(b == null ? List.of() : b));
	}
}
