package com.repl.vendor.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Optional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.repl.vendor.config.AppProperties;

/**
 * Issues, renews and checks the login token. No library needed — the JDK's HMAC-SHA256.
 *
 *   token = base64url("empCode|expiresAt|loginAt|ROLE1,ROLE2") + "." + base64url(HMAC-SHA256)
 *
 * Session rules (industry-standard idle timeout):
 *   - a token is valid for app.auth.idle-minutes (30) after it was issued;
 *   - every authorised call gets a renewed token back (AuthInterceptor), so an active user stays
 *     signed in and an idle one is signed out 30 minutes after their last call;
 *   - however active, a session ends app.auth.max-session-hours (10) after login.
 *
 * The signature is made with app.auth.token-secret, so a token cannot be changed (another
 * employee code, an extra role, a later expiry) without the server noticing. Nothing is stored
 * on the server: the token itself is the session.
 */
@Component
public class TokenService {

	private static final Logger log = LoggerFactory.getLogger(TokenService.class);
	private static final String ALGORITHM = "HmacSHA256";
	private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
	private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

	private final byte[] key;
	private final Duration idle;
	private final Duration maxSession;

	public TokenService(AppProperties props) {
		var secret = props.auth().tokenSecret();
		if (secret == null || secret.isBlank()) {
			key = new byte[32];
			new SecureRandom().nextBytes(key);
			log.warn("app.auth.token-secret is not set: a random key is used, so everyone must log in again "
					+ "after every restart. Set it in application.properties.");
		} else {
			key = secret.trim().getBytes(StandardCharsets.UTF_8);
			if (key.length < 32) {
				log.warn("app.auth.token-secret is shorter than 32 characters; use a longer random value.");
			}
		}
		idle = Duration.ofMinutes(Math.max(1, props.auth().idleMinutes()));
		maxSession = Duration.ofHours(Math.max(1, props.auth().maxSessionHours()));
	}

	/** A new session, at login. */
	public String issue(long empCode, Collection<String> roles) {
		return token(empCode, roles, Instant.now().getEpochSecond());
	}

	/** The same session with its idle time restarted (sent back on every authorised call). */
	public String renew(AuthUser user) {
		return token(user.empCode(), user.roles(), user.loginAt());
	}

	/** The employee in a valid, unexpired token; empty for anything else. */
	public Optional<AuthUser> verify(String token) {
		if (token == null || token.isBlank()) {
			return Optional.empty();
		}
		var parts = token.trim().split("\\.");
		if (parts.length != 2) {
			return Optional.empty();
		}
		try {
			if (!MessageDigest.isEqual(sign(parts[0]), DECODER.decode(parts[1]))) {
				return Optional.empty();
			}
			var fields = new String(DECODER.decode(parts[0]), StandardCharsets.UTF_8).split("\\|", 4);
			if (fields.length != 4) {
				return Optional.empty();
			}
			long empCode = Long.parseLong(fields[0]);
			long expires = Long.parseLong(fields[1]);
			long loginAt = Long.parseLong(fields[2]);
			long now = Instant.now().getEpochSecond();
			if (now >= expires || now >= loginAt + maxSession.toSeconds()) {
				return Optional.empty();
			}
			var roles = new LinkedHashSet<String>();
			Arrays.stream(fields[3].split(",")).map(String::trim).filter(r -> !r.isEmpty()).forEach(roles::add);
			return Optional.of(new AuthUser(empCode, roles, loginAt));
		} catch (IllegalArgumentException malformed) { // bad base64 or number
			return Optional.empty();
		}
	}

	private String token(long empCode, Collection<String> roles, long loginAt) {
		long now = Instant.now().getEpochSecond();
		// Idle limit from now, but never past the end of the whole session.
		long expires = Math.min(now + idle.toSeconds(), loginAt + maxSession.toSeconds());
		var payload = empCode + "|" + expires + "|" + loginAt + "|" + String.join(",", roles);
		var encoded = ENCODER.encodeToString(payload.getBytes(StandardCharsets.UTF_8));
		return encoded + "." + ENCODER.encodeToString(sign(encoded));
	}

	private byte[] sign(String data) {
		try {
			var mac = Mac.getInstance(ALGORITHM);
			mac.init(new SecretKeySpec(key, ALGORITHM));
			return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("HMAC-SHA256 is not available", e);
		}
	}
}
