package com.repl.vendor.exception;

import com.repl.vendor.dto.response.ApiResponse;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Turns every error into the same {@link ApiResponse} envelope, with the right HTTP status and
 * a message fit to show a user. Stack traces go to the log only.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(ApiException.class)
	public ResponseEntity<ApiResponse<Void>> api(ApiException e) {
		return ApiResponse.error(e.status(), e.getMessage());
	}

	/** @Valid failures on JSON bodies and form/multipart bindings. */
	@ExceptionHandler(BindException.class)
	public ResponseEntity<ApiResponse<Void>> validation(BindException e) {
		String message = e.getFieldErrors().stream()
				.map(f -> f.getDefaultMessage() == null ? f.getField() + " is invalid." : f.getDefaultMessage())
				.distinct()
				.collect(Collectors.joining(" "));
		return ApiResponse.error(HttpStatus.BAD_REQUEST, message.isBlank() ? "Invalid request." : message);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiResponse<Void>> unreadable(HttpMessageNotReadableException e) {
		log.warn("Unreadable request body: {}", e.getMostSpecificCause().getMessage());
		return ApiResponse.error(HttpStatus.BAD_REQUEST, "The request body is not in the expected format.");
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<ApiResponse<Void>> missing(MissingServletRequestParameterException e) {
		return ApiResponse.error(HttpStatus.BAD_REQUEST, "\"" + e.getParameterName() + "\" is required.");
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiResponse<Void>> mismatch(MethodArgumentTypeMismatchException e) {
		return ApiResponse.error(HttpStatus.BAD_REQUEST, "\"" + e.getName() + "\" is not valid.");
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ApiResponse<Void>> tooLarge(MaxUploadSizeExceededException e) {
		return ApiResponse.error(HttpStatus.PAYLOAD_TOO_LARGE, "Each attachment can be up to 2 MB.");
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiResponse<Void>> noRoute(NoResourceFoundException e) {
		return ApiResponse.error(HttpStatus.NOT_FOUND, "No such endpoint.");
	}

	/**
	 * A database problem. Told apart so the message is true:
	 *   - a value in the database that the application cannot read (e.g. a column whose type
	 *     no longer matches the code)  -> 500 "could not be read"
	 *   - a row the database refused on save (too long, duplicate key, missing value)
	 *                                                                   -> 409 "could not be saved"
	 */
	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ApiResponse<Void>> integrity(DataIntegrityViolationException e) {
		if (isReadProblem(e)) {
			log.error("Database value could not be read", e);
			return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR,
					"Some data could not be read from the database. Please contact the administrator.");
		}
		log.error("Database rejected the row", e);
		return ApiResponse.error(HttpStatus.CONFLICT, "That could not be saved. A value may be too long or already in use.");
	}

	/** Any other database failure (connection lost, server busy, bad SQL …). */
	@ExceptionHandler(DataAccessException.class)
	public ResponseEntity<ApiResponse<Void>> database(DataAccessException e) {
		log.error("Database error", e);
		var message = String.valueOf(e.getMostSpecificCause().getMessage());
		if (message.contains("Too many connections") || e instanceof DataAccessResourceFailureException) {
			return ApiResponse.error(HttpStatus.SERVICE_UNAVAILABLE,
					"The database is busy or unreachable. Please try again in a moment.");
		}
		return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "A database error occurred. Please try again.");
	}

	/** A value read from the database could not be converted (a SELECT failed, not a save). */
	private static boolean isReadProblem(Throwable e) {
		for (var t = e; t != null; t = t.getCause()) {
			var m = String.valueOf(t.getMessage());
			if (m.contains("Could not extract column") || m.contains("Cannot determine value type")) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The browser closed the connection before the response was written (page refreshed or left
	 * while a request was running). Not a server error and nobody is left to answer, so it is
	 * logged in one line, without a stack trace, and no body is written.
	 */
	@ExceptionHandler(AsyncRequestNotUsableException.class)
	public void clientGone(AsyncRequestNotUsableException e) {
		log.debug("Client closed the connection: {}", e.getMessage());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Void>> unexpected(Exception e) {
		if (isClientAbort(e)) {
			log.debug("Client closed the connection: {}", e.getMessage());
			return null;
		}
		log.error("Unhandled exception", e);
		return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "Server error. Please try again.");
	}

	/** True when the cause chain is Tomcat's ClientAbortException (browser went away). */
	private static boolean isClientAbort(Throwable e) {
		for (var t = e; t != null; t = t.getCause()) {
			if (t.getClass().getSimpleName().equals("ClientAbortException")) {
				return true;
			}
		}
		return false;
	}
}
