package com.family.secretsanta.messaging;

import com.family.secretsanta.model.Member;
import com.family.secretsanta.model.Settings;
import jakarta.mail.*;
import jakarta.mail.internet.*;

import java.util.Properties;

/** Sends festive HTML + plain-text email over SMTP (e.g. Gmail with an app password). */
public class EmailMessenger implements Messenger {
    private final Settings settings;
    private final String password;

    public EmailMessenger(Settings settings, String password) {
        this.settings = settings;
        this.password = password;
    }

    @Override
    public void send(Member to, String subject, String body) throws Exception {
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
        msg.setSubject(subject, "UTF-8");

        MimeBodyPart text = new MimeBodyPart();
        text.setText(body, "UTF-8");
        MimeBodyPart html = new MimeBodyPart();
        html.setContent(toHtml(body), "text/html; charset=UTF-8");
        MimeMultipart alt = new MimeMultipart("alternative");
        alt.addBodyPart(text);
        alt.addBodyPart(html);
        msg.setContent(alt);
        Transport.send(msg);
    }

    static String toHtml(String body) {
        String esc = body.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\n", "<br>");
        return """
            <div style="background:#0f3d2e;padding:28px;font-family:Georgia,serif">
              <div style="max-width:560px;margin:auto;background:#fffdf7;border-radius:14px;
                          border:4px solid #b3202a;overflow:hidden">
                <div style="background:repeating-linear-gradient(45deg,#b3202a 0 14px,#fff 14px 28px);height:14px"></div>
                <div style="padding:26px 30px;color:#2b2b2b;font-size:16px;line-height:1.55">
                  <div style="text-align:center;font-size:40px">&#127876; &#127873; &#127877;</div>
                  <h1 style="text-align:center;color:#b3202a;font-style:italic;margin:6px 0 18px">Family Secret Santa</h1>
                  %s
                </div>
                <div style="background:repeating-linear-gradient(45deg,#1b5e3f 0 14px,#fff 14px 28px);height:14px"></div>
              </div>
            </div>""".formatted(esc);
    }
}
