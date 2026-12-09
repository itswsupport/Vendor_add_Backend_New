package com.repl.vendor.dto.response;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * The one response envelope every endpoint returns:
 *
 * <pre>{ "success": true, "message": "...", "data": ..., "timestamp": "..." }</pre>
 *
 * The HTTP status code is the real one (200, 201, 400, 404, 409, 500 â€¦); success mirrors it so
 * the frontend can read either.
 */
public record ApiResponse<T>(boolean success, String message, T data, Instant timestamp) {

	public static <T> ResponseEntity<ApiResponse<T>> ok(T data) {
		return ResponseEntity.ok(new ApiResponse<>(true, "Success", data, Instant.now()));
	}

	public static <T> ResponseEntity<ApiResponse<T>> ok(String message, T data) {
		return ResponseEntity.ok(new ApiResponse<>(true, message, data, Instant.now()));
	}

	public static <T> ResponseEntity<ApiResponse<T>> created(String message, T data) {
		return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(true, message, data, Instant.now()));
	}

	public static ResponseEntity<ApiResponse<Void>> error(HttpStatus status, String message) {
		return ResponseEntity.status(status).body(new ApiResponse<>(false, message, null, Instant.now()));
	}
}
