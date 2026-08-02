package com.pixplatform.domain.messaging;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class PixProcessMessage {

    private final String transactionId;

    @JsonCreator
    public PixProcessMessage(@JsonProperty("transactionId") String transactionId) {
        this.transactionId = transactionId;
    }

    public String getTransactionId() {
        return transactionId;
    }
}
