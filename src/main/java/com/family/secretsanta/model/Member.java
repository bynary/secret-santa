package com.family.secretsanta.model;

import java.util.UUID;

/** A family member taking part (or not) in the gift exchange. */
public class Member {

    /** How a member is told who they are buying for. */
    public enum Channel {
        // IMESSAGE is kept as the constant name so existing data files still load; it means "text message".
        EMAIL("Email"), IMESSAGE("Text message"), BOTH("Email + text");

        private final String label;
        Channel(String label) { this.label = label; }
        public boolean usesEmail() { return this != IMESSAGE; }
        public boolean usesMessages() { return this != EMAIL; }
        @Override public String toString() { return label; }
    }

    /** The kind of phone someone has, which decides how their text message is sent and formatted. */
    public enum Platform {
        IPHONE("iPhone (iMessage)", "iPhone"),
        ANDROID("Android", "Android"),
        BASIC("Basic phone (plain SMS)", "basic phone");

        private final String label;
        private final String shortLabel;
        Platform(String label, String shortLabel) { this.label = label; this.shortLabel = shortLabel; }
        public String shortLabel() { return shortLabel; }
        @Override public String toString() { return label; }
    }

    private String id = UUID.randomUUID().toString();
    private String name = "";
    private String email = "";
    private String phone = "";
    private Channel channel = Channel.EMAIL;
    private Platform platform = Platform.IPHONE;
    private String spouseId;
    private String wishList = "";
    private boolean active = true;

    public Member() { }

    public Member(String name) { this.name = name; }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name == null ? "" : name.trim(); }
    public String getEmail() { return email == null ? "" : email; }
    public void setEmail(String email) { this.email = email == null ? "" : email.trim(); }
    public String getPhone() { return phone == null ? "" : phone; }
    public void setPhone(String phone) { this.phone = phone == null ? "" : phone.trim(); }
    public Channel getChannel() { return channel == null ? Channel.EMAIL : channel; }
    public void setChannel(Channel channel) { this.channel = channel; }
    public Platform getPlatform() { return platform == null ? Platform.IPHONE : platform; }
    public void setPlatform(Platform platform) { this.platform = platform; }
    public String getSpouseId() { return spouseId; }
    public void setSpouseId(String spouseId) { this.spouseId = spouseId; }
    public String getWishList() { return wishList == null ? "" : wishList; }
    public void setWishList(String wishList) { this.wishList = wishList == null ? "" : wishList.trim(); }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override public String toString() { return name; }
}
