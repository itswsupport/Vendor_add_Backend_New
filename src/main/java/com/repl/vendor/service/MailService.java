package com.repl.vendor.service;

/** Sends HTML mail in the background. Never throws to the caller. */
public interface MailService {

	/**
	 * One message. cc and replyTo may be null.
	 * replyTo = the person whose action caused the mail. The FROM always stays the configured
	 * no-reply mailbox (Office 365 only sends as the account it logs in with) — same as TMS.
	 */
	record Mail(String to, String cc, String replyTo, String subject, String html) {
	}

	void send(Mail mail);
}
