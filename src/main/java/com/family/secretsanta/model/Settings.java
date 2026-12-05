package com.family.secretsanta.model;

/** Organizer preferences. The SMTP password is NOT stored here (see SecretStore). */
public class Settings {
    public static final String DEFAULT_TEMPLATE = """
            Ho ho ho, {giver}!

            The elves have drawn names for the {year} family Secret Santa, and you are the Secret Santa for:

                    {recipient}

            {wishlist}Spending limit: {budget}
            Gift exchange: {exchangeDate}

            Remember: it's a secret! Don't tell anyone, not even your spouse.

            Merry Christmas!
            The North Pole Workshop""";

    private String smtpHost = "smtp.gmail.com";
    private int smtpPort = 587;
    private String smtpUser = "";
    private String fromName = "Santa's Workshop";
    private String subject = "Your {year} Secret Santa assignment";
    private String messageTemplate = DEFAULT_TEMPLATE;
    private String budget = "$50";
    private String exchangeDate = "Christmas Day";
    private int historyYears = 2;
    private int sendHour = 9;

    public String getSmtpHost() { return smtpHost; }
    public void setSmtpHost(String v) { smtpHost = v.trim(); }
    public int getSmtpPort() { return smtpPort; }
    public void setSmtpPort(int v) { smtpPort = v; }
    public String getSmtpUser() { return smtpUser == null ? "" : smtpUser; }
    public void setSmtpUser(String v) { smtpUser = v.trim(); }
    public String getFromName() { return fromName; }
    public void setFromName(String v) { fromName = v.trim(); }
    public String getSubject() { return subject; }
    public void setSubject(String v) { subject = v; }
    public String getMessageTemplate() {
        return messageTemplate == null || messageTemplate.isBlank() ? DEFAULT_TEMPLATE : messageTemplate;
    }
    public void setMessageTemplate(String v) { messageTemplate = v; }
    public String getBudget() { return budget; }
    public void setBudget(String v) { budget = v.trim(); }
    public String getExchangeDate() { return exchangeDate; }
    public void setExchangeDate(String v) { exchangeDate = v.trim(); }
    public int getHistoryYears() { return historyYears; }
    public void setHistoryYears(int v) { historyYears = Math.max(0, v); }
    public int getSendHour() { return sendHour; }
    public void setSendHour(int v) { sendHour = Math.max(0, Math.min(23, v)); }
}
