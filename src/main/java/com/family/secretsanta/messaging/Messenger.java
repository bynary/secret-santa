package com.family.secretsanta.messaging;

import com.family.secretsanta.model.Member;

public interface Messenger {
    void send(Member to, String subject, String body) throws Exception;
}
