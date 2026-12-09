package com.repl.vendor.model;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** vas_level_mst — the approval levels offered when setting up a reporting level. Read only. */
@Entity
@Immutable
@Table(name = "vas_level_mst")
public class LevelMaster {

	@Id
	@Column(name = "id")
	private Long id;

	@Column(name = "level")
	private Long level;

	@Column(name = "level_description")
	private String description;

	protected LevelMaster() {
	}

	public Long getId() { return id; }
	public Long getLevel() { return level; }
	public String getDescription() { return description; }
}
