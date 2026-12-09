package com.repl.vendor.dto.response;

import com.repl.vendor.model.Plant;

public record PlantRef(Long id, String code, String name) {

	public static PlantRef of(Plant p) {
		return p == null ? null : new PlantRef(p.getId(), p.getCode(), p.getName());
	}
}
