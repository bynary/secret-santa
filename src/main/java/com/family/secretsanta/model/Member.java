package com.family.secretsanta.model;

import java.util.UUID;

/** A family member taking part (or not) in the gift exchange. */
public class Member {

    /** How a member is told who they are buying for. */
    public enum Channel {
        EMAIL("Email"), IMESSAGE("iMessage / SMS"), BOTH("Email + iMessage");

        private final String label;
        Channel(String label) { this.label = label; }
        public boolean usesEmail() { return this != IMESSAGE; }
        public boolean usesMessages() { return this != EMAIL; }
        @Override public String toString() { return label; }
    }

    private String id = UUID.randomUUID().toString();
    private String name = "";
    private String email = "";
    private String phone = "";
    private Channel channel = Channel.EMAIL;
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
    public String getSpouseId() { return spouseId; }
    public void setSpouseId(String spouseId) { this.spouseId = spouseId; }
    public String getWishList() { return wishList == null ? "" : wishList; }
    public void setWishList(String wishList) { this.wishList = wishList == null ? "" : wishList.trim(); }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override public String toString() { return name; }
}
