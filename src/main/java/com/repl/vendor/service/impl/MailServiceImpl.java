package com.repl.vendor.service.impl;

import java.util.Properties;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import com.repl.vendor.config.AppProperties;
import com.repl.vendor.model.EmailConfiguration;
import com.repl.vendor.repository.EmailConfigurationRepository;
import com.repl.vendor.service.MailService;

/**
 * Sends mail on a background (virtual) thread so a slow SMTP server never holds up a save.
 * SMTP settings come from email_configuration row 1.
 *
 * Every mail is first PRINTED in the console (same block as TMS: FROM / REPLY-TO / TO / CC /
 * SUBJECT / BODY). NOTE: the actual sender.send(...) call below is commented out, so NO mail
 * leaves the server — it is console print only, even with app.mail.enabled=true.
 */
@Service
public class MailServiceImpl implements MailService {

	private static final Logger log = LoggerFactory.getLogger(MailServiceImpl.class);

	private final EmailConfigurationRepository configs;
	private final AppProperties props;

	public MailServiceImpl(EmailConfigurationRepository configs, AppProperties props) {
		this.configs = configs;
		this.props = props;
	}

	@Async
	@Override
	public void send(Mail mail) {
		// The configuration is read first so FROM can be shown in the trace below. If the row is
		// missing the mail cannot be sent at all, but the trace still prints and says why.
		EmailConfiguration config = null;
		try {
			config = configs.findById(1L).orElse(null);
		} catch (Exception lookupFailure) {
			System.out.println("[VAS-MAIL] could not read email_configuration: " + lookupFailure.getMessage());
		}
		String fromAddress = config == null ? "(no email_configuration row — cannot send)" : config.getFrom();

		// Printed like a real mail header (same as TMS), so the console answers "who sent it,
		// to whom, who else is in the loop" at a glance.
		System.out.println();
		System.out.println("=================== VAS MAIL ===================");
		System.out.println(" FROM     : " + fromAddress);
		System.out.println(" REPLY-TO : " + (isBlank(mail.replyTo()) ? "(none — replies go to the no-reply box)" : mail.replyTo()));
		System.out.println(" TO       : " + (isBlank(mail.to()) ? "(no email address saved for this employee)" : mail.to()));
		// The CC line prints only when the mail actually carries one.
		if (!isBlank(mail.cc())) {
			System.out.println(" CC       : " + mail.cc());
		}
		System.out.println(" SUBJECT  : " + mail.subject());
		System.out.println(" BODY     : ");
		System.out.println(plainText(mail.html()));
		System.out.println("================================================");

		if (config == null || isBlank(mail.to())) {
			System.out.println("[VAS-MAIL] NOT SENT — " + (config == null ? "no email_configuration row" : "no TO address"));
			return;
		}
		if (!props.mail().enabled()) {
			System.out.println("[VAS-MAIL] NOT SENT — console print only (app.mail.enabled=false)");
			return;
		}
		try {
			var sender = new JavaMailSenderImpl();
			sender.setHost(config.getHost());
			sender.setPort(config.getPort() == null ? 587 : config.getPort());
			sender.setUsername(config.getUsername());
			sender.setPassword(config.getPassword());
			Properties p = sender.getJavaMailProperties();
			p.put("mail.smtp.auth", "true");
			p.put("mail.smtp.starttls.enable", "true");

			var message = sender.createMimeMessage();
			var helper = new MimeMessageHelper(message, true, "UTF-8");
			// Envelope FROM has to stay the authenticated mailbox — Office 365 rejects mail sent as
			// anyone else. Reply-To carries the actual person instead.
			helper.setFrom(config.getFrom());
			if (!isBlank(mail.replyTo())) {
				helper.setReplyTo(mail.replyTo());
			}
			helper.setTo(mail.to());
			// CC accepts one address or a comma-separated list ("a@x.com,b@x.com").
			if (!isBlank(mail.cc())) {
				helper.setCc(mail.cc().split("\\s*,\\s*"));
			}
			helper.setSubject(mail.subject());
			helper.setText(mail.html(), true);

			// MAIL SEND — commented out for now: the mail is fully built but NOT sent.
			// To start sending, uncomment the next line (and set app.mail.enabled=true).
//			sender.send(message);

			System.out.println("[VAS-MAIL] NOT SENT — console print only (live send stays commented out)");
		} catch (Exception e) {
			// Never fail the business action because of mail: say what broke and carry on.
			System.out.println("[VAS-MAIL] FAILED for TO=" + mail.to() + " | CC=" + mail.cc() + " | cause="
					+ e.getClass().getSimpleName() + ": " + e.getMessage());
			log.error("Mail \"{}\" to {} failed", mail.subject(), mail.to(), e);
		}
	}

	private static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}

	/** The HTML body as readable console text: one line per table row / <br>, tags removed. */
	private static String plainText(String html) {
		if (html == null) {
			return "(empty)";
		}
		String text = html.replaceAll("(?i)<br\\s*/?>|</tr>", "\n").replaceAll("<[^>]+>", " ");
		text = HtmlUtils.htmlUnescape(text);
		return text.lines().map(l -> l.replaceAll("[ \t]+", " ").trim()).filter(l -> !l.isEmpty())
				.map(l -> "   " + l).collect(Collectors.joining("\n"));
	}
}
