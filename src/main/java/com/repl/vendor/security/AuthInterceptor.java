package com.repl.vendor.security;

import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.repl.vendor.exception.ApiException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Runs before every endpoint (registered in WebConfig):
 *
 *   1. Who is calling — the login token from "Authorization: Bearer <token>". Missing, changed
 *      or expired → 401. Attachments open in a new browser tab, which cannot send a header, so
 *      for those (GET /vendor-requests/{id}/documents/...) the token may come as ?access_token=.
 *   2. Sliding session: an allowed call gets a renewed token back in the X-Auth-Token response
 *      header, restarting the 30-minute idle time (see TokenService).
 *   3. Role rules by path (below). Finer rules — "only your own requests", "only requests
 *      assigned to you" — are in the controllers and services.
 *
 *   Open (no token)        POST /auth/login, POST /auth/logout
 *   ADMIN only             /login-access/**, /reporting-levels/**,
 *                          and every change (POST/PUT/DELETE) to /categories, /sub-categories, /roles
 *   Any role but EMPLOYEE  /reports/**   (same rule as the Vendor Reports menu)
 *   Approvers only         /approvals/**
 *   Any signed-in user     everything else
 *
 * Errors are thrown as ApiException, so GlobalExceptionHandler answers with the usual envelope.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

	/** Request attribute the signed-in AuthUser is kept under (read by CurrentUserResolver). */
	public static final String USER_ATTRIBUTE = AuthUser.class.getName();

	/** Response header carrying the renewed token (sliding 30-minute session). */
	public static final String RENEWED_TOKEN_HEADER = "X-Auth-Token";

	private static final String BEARER = "Bearer ";
	private static final String TOKEN_PARAM = "access_token";

	private final TokenService tokens;

	public AuthInterceptor(TokenService tokens) {
		this.tokens = tokens;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
			return true; // CORS pre-flight
		}
		var path = pathOf(request);
		if (path.equals("/auth/login") || path.equals("/auth/logout")) {
			return true;
		}

		var user = tokens.verify(tokenOf(request, path))
				.orElseThrow(() -> ApiException.unauthorized("Your session has expired. Please log in again."));
		request.setAttribute(USER_ATTRIBUTE, user);

		checkRole(user, request.getMethod(), path);

		// Sliding session: every allowed call restarts the 30-minute idle time. The frontend
		// replaces its stored token with this one.
		response.setHeader(RENEWED_TOKEN_HEADER, tokens.renew(user));
		return true;
	}

	private static void checkRole(AuthUser user, String method, String path) {
		boolean change = !"GET".equalsIgnoreCase(method);

		if (under(path, "/login-access") || under(path, "/reporting-levels")
				|| (change && (under(path, "/categories") || under(path, "/sub-categories") || under(path, "/roles")))) {
			if (!user.isAdmin()) {
				throw ApiException.forbidden("Only an administrator can do this.");
			}
		}
		// Vendor Reports: the REPORT-VIEWER role, or ADMIN / MD / JMD by default (Login Access).
		// What they see is limited to their row's scope (ReportAccess).
		if (under(path, "/reports") && !user.isReportViewer()) {
			throw ApiException.forbidden("You do not have access to Vendor Reports. "
					+ "Please ask the admin to give you the REPORT-VIEWER role in Login Access.");
		}
		if (under(path, "/approvals") && !user.isApprover()) {
			throw ApiException.forbidden("You do not have an approver role.");
		}
	}

	private static String tokenOf(HttpServletRequest request, String path) {
		var header = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (header != null && header.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
			return header.substring(BEARER.length()).trim();
		}
		boolean document = "GET".equalsIgnoreCase(request.getMethod()) && path.startsWith("/vendor-requests/")
				&& path.contains("/documents/");
		return document ? request.getParameter(TOKEN_PARAM) : null;
	}

	/** The path inside the application: "/vendor/approvals/" → "/approvals". */
	private static String pathOf(HttpServletRequest request) {
		var path = request.getRequestURI().substring(request.getContextPath().length());
		while (path.length() > 1 && path.endsWith("/")) {
			path = path.substring(0, path.length() - 1);
		}
		return path.isEmpty() ? "/" : path;
	}

	private static boolean under(String path, String prefix) {
		return path.equals(prefix) || path.startsWith(prefix + "/");
	}
}
