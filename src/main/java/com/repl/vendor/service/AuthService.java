package com.repl.vendor.service;

import com.repl.vendor.dto.request.LoginRequest;
import com.repl.vendor.dto.response.LoginResponse;

/** Sign-in: checks the employee (and password when enabled) and returns their VAS roles. */
public interface AuthService {

	LoginResponse login(LoginRequest request);
}