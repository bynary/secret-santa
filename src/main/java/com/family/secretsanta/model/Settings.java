package com.family.secretsanta.model;

/** Organizer preferences. The SMTP password is NOT stored here (see SecretStore). */
public class Settings {
    public static final String DEFAULT_NOTE =
            "Remember: it's a secret! Don't tell anyone, not even your spouse.";
    public static final String DEFAULT_SUBJECT = "Your {year} Secret Santa assignment is here!";

    private String smtpHost = "smtp.gmail.com";
    private int smtpPort = 587;
    private String smtpUser = "";
    private String fromName = "Santa's Workshop";
    private String subject = DEFAULT_SUBJECT;
    private String personalNote = DEFAULT_NOTE;
    private String budget = "$50";
    private String exchangeDate = "Christmas Day";
    private int historyYears = 2;
    private int sendHour = 9;
    private boolean loginItemConfigured;

    public String getSmtpHost() { return smtpHost; }
    public void setSmtpHost(String v) { smtpHost = v.trim(); }
    public int getSmtpPort() { return smtpPort; }
    public void setSmtpPort(int v) { smtpPort = v; }
    public String getSmtpUser() { return smtpUser == null ? "" : smtpUser; }
    public void setSmtpUser(String v) { smtpUser = v.trim(); }
    public String getFromName() { return fromName == null ? "" : fromName; }
    public void setFromName(String v) { fromName = v.trim(); }
    public String getSubject() { return subject == null || subject.isBlank() ? DEFAULT_SUBJECT : subject; }
    public void setSubject(String v) { subject = v; }
    /** A short line from the organizer, shown in every message. */
    public String getPersonalNote() { return personalNote == null ? DEFAULT_NOTE : personalNote; }
    public void setPersonalNote(String v) { personalNote = v == null ? "" : v.trim(); }
    public String getBudget() { return budget == null ? "" : budget; }
    public void setBudget(String v) { budget = v.trim(); }
    public String getExchangeDate() { return exchangeDate == null ? "" : exchangeDate; }
    public void setExchangeDate(String v) { exchangeDate = v.trim(); }
    public int getHistoryYears() { return historyYears; }
    public void setHistoryYears(int v) { historyYears = Math.max(0, v); }
    /** Whether "Open at login" has been set up (or turned off) at least once; it defaults to on. */
    public boolean isLoginItemConfigured() { return loginItemConfigured; }
    public void setLoginItemConfigured(boolean v) { loginItemConfigured = v; }
    public int getSendHour() { return sendHour; }
    public void setSendHour(int v) { sendHour = Math.max(0, Math.min(23, v)); }
}
