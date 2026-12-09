package com.repl.vendor.model;

import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * emp_details_mst — the shared employee master. READ ONLY: this application never writes it.
 * Only the columns VAS needs are mapped.
 */
@Entity
@Immutable
@Table(name = "emp_details_mst")
public class Employee {

	@Id
	@Column(name = "emp_id")
	private Long id;

	@Column(name = "emp_code")
	private Long empCode;

	/** BCrypt hash. Never sent to the browser — no response DTO carries it. */
	@Column(name = "emp_pass")
	private String password;

	@Column(name = "emp_fname")
	private String firstName;

	@Column(name = "emp_mname")
	private String middleName;

	@Column(name = "emp_lname")
	private String lastName;

	@Column(name = "emp_email")
	private String email;

	@Column(name = "emp_mobile")
	private String mobile;

	@Column(name = "emp_status")
	private Integer status;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "dept_id", insertable = false, updatable = false)
	private Department department;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "desig_id", insertable = false, updatable = false)
	private Designation designation;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "plant_id", insertable = false, updatable = false)
	private Plant plant;

	protected Employee() {
	}

	/** "First Last" — how the screens show a person. */
	public String fullName() {
		return join(firstName, lastName);
	}

	/** "First Middle Last" — used in email bodies, as the old mails did. */
	public String fullNameWithMiddle() {
		return join(firstName, middleName, lastName);
	}

	private static String join(String... parts) {
		return Stream.of(parts).filter(Objects::nonNull).map(String::trim)
				.filter(s -> !s.isEmpty()).collect(Collectors.joining(" "));
	}

	public Long getId() { return id; }
	public Long getEmpCode() { return empCode; }
	public String getPassword() { return password; }
	public String getFirstName() { return firstName; }
	public String getMiddleName() { return middleName; }
	public String getLastName() { return lastName; }
	public String getEmail() { return email; }
	public String getMobile() { return mobile; }
	public Integer getStatus() { return status; }
	public Department getDepartment() { return department; }
	public Designation getDesignation() { return designation; }
	public Plant getPlant() { return plant; }
}
