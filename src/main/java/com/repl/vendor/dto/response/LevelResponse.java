package com.repl.vendor.dto.response;

import com.repl.vendor.model.LevelMaster;

public record LevelResponse(Long id, Long level, String description) {

	public static LevelResponse of(LevelMaster l) {
		return new LevelResponse(l.getId(), l.getLevel(), l.getDescription());
	}
}
