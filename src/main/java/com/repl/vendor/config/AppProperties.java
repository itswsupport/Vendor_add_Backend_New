package com.repl.vendor.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Typed "app.*" settings from application.properties, as an immutable record.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
		@DefaultValue("/upload/vendor/") String uploadDir,
		@DefaultValue Login login,
		@DefaultValue Auth auth,
		@DefaultValue Mail mail,
		@DefaultValue Cors cors) {

	public record Login(@DefaultValue("true") boolean passwordVerify) {
	}

	/**
	 * Login session (see security.TokenService).
	 *   tokenSecret         signs the tokens; keep it secret and long (32+ characters). Empty = a
	 *                       random key per start, so everyone must log in again after each restart.
	 *   idleMinutes         the session ends after this many minutes with no call to the backend;
	 *                       every call renews it (sliding session).
	 *   maxSessionHours     a session never lasts longer than this from login, however active.
	 */
	public record Auth(@DefaultValue("") String tokenSecret, @DefaultValue("30") int idleMinutes,
			@DefaultValue("10") int maxSessionHours) {
	}

	/** Mail (see MailServiceImpl). enabled=false: mails are only logged. */
	public record Mail(
			@DefaultValue("false") boolean enabled,
			@DefaultValue("https://www.rucha.co.in/portal/") String portalLink) {
	}

	public record Cors(@DefaultValue("*") List<String> allowedOrigins) {
	}
}
