package com.pixplatform.domain.messaging;

public final class PixQueues {

    public static final String EXCHANGE = "pix.exchange";
    public static final String ROUTING_KEY = "pix.process";
    public static final String QUEUE = "pix.process.queue";
    public static final String DLX = "pix.dlx";
    public static final String DLQ = "pix.process.dlq";
    public static final String DLQ_ROUTING_KEY = "pix.process.dlq";

    private PixQueues() {
    }
}
