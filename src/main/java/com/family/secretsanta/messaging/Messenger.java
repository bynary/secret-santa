package com.family.secretsanta.messaging;

import com.family.secretsanta.model.Member;

public interface Messenger {
    /** Formats {@code a} for this channel (and the member's phone platform) and delivers it. */
    void send(Member to, Assignment a) throws Exception;
}
