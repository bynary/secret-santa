package com.family.secretsanta.messaging;

import com.family.secretsanta.model.Member;
import com.family.secretsanta.model.Settings;
import jakarta.mail.*;
import jakarta.mail.internet.*;

import java.util.Properties;

/** Sends the festive HTML holiday-card email (with a plain-text copy) over SMTP (e.g. Gmail with an app password). */
public class EmailMessenger implements Messenger {
    private final Settings settings;
    private final String password;

    public EmailMessenger(Settings settings, String password) {
        this.settings = settings;
        this.password = password;
    }

    @Override
    public void send(Member to, Assignment a) throws Exception {
        if (to.getEmail().isBlank()) throw new IllegalStateException(to.getName() + " has no email address");
        if (settings.getSmtpUser().isBlank() || password.isBlank()) {
            throw new IllegalStateException("Email isn't set up yet. Add your SMTP account in Settings.");
        }
        Properties p = new Properties();
        p.put("mail.smtp.host", settings.getSmtpHost());
        p.put("mail.smtp.port", String.valueOf(settings.getSmtpPort()));
        p.put("mail.smtp.auth", "true");
        p.put("mail.smtp.connectiontimeout", "15000");
        p.put("mail.smtp.timeout", "15000");
        if (settings.getSmtpPort() == 465) {
            p.put("mail.smtp.ssl.enable", "true");
        } else {
            p.put("mail.smtp.starttls.enable", "true");
            p.put("mail.smtp.starttls.required", "true");
        }
        Session session = Session.getInstance(p, new Authenticator() {
            @Override protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(settings.getSmtpUser(), password);
            }
        });
        MimeMessage msg = new MimeMessage(session);
        msg.setFrom(new InternetAddress(settings.getSmtpUser(), settings.getFromName(), "UTF-8"));
        msg.setRecipient(Message.RecipientType.TO, new InternetAddress(to.getEmail(), to.getName(), "UTF-8"));
        msg.setSubject(a.renderedSubject(), "UTF-8");

        MimeBodyPart text = new MimeBodyPart();
        text.setText(MessageFormatter.emailText(a), "UTF-8");
        MimeBodyPart html = new MimeBodyPart();
        html.setContent(MessageFormatter.emailHtml(a), "text/html; charset=UTF-8");
        MimeMultipart alt = new MimeMultipart("alternative");
        alt.addBodyPart(text);
        alt.addBodyPart(html);
        msg.setContent(alt);
        Transport.send(msg);
    }
}
