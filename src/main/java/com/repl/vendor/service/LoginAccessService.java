package com.repl.vendor.service;

import java.util.List;

import com.repl.vendor.dto.request.LoginAccessRequest;
import com.repl.vendor.dto.response.LoginAccessResponse;

/** Login access: ONE row per employee + role, with plants / categories / sub categories as lists. */
public interface LoginAccessService {

	List<LoginAccessResponse> list();

	LoginAccessResponse create(LoginAccessRequest request, Long actor);

	LoginAccessResponse update(long id, LoginAccessRequest request);
}
