package com.repl.vendor.model;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** email_configuration — SMTP settings (row id 1 is used). Read only. */
@Entity
@Immutable
@Table(name = "email_configuration")
public class EmailConfiguration {

	@Id
	@Column(name = "id")
	private Long id;

	@Column(name = "host_name")
	private String host;

	@Column(name = "port_no")
	private Integer port;

	@Column(name = "user_name")
	private String username;

	@Column(name = "user_password")
	private String password;

	@Column(name = "user_from")
	private String from;

	protected EmailConfiguration() {
	}

	public Long getId() { return id; }
	public String getHost() { return host; }
	public Integer getPort() { return port; }
	public String getUsername() { return username; }
	public String getPassword() { return password; }
	public String getFrom() { return from; }
}
