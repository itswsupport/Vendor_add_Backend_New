package com.repl.vendor.dto.response;

import java.util.List;

/**
 * The signed-in employee, the VAS roles they hold (e.g. ["ADMIN", "APPROVER-1"]) and the login
 * token the frontend sends back on every call ("Authorization: Bearer <token>").
 * The frontend picks the landing dashboard from the roles.
 */
public record LoginResponse(EmployeeDetail employee, List<String> roles, String token) {
}
