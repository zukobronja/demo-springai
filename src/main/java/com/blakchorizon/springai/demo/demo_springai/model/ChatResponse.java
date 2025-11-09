package com.blakchorizon.springai.demo.demo_springai.model;

import lombok.Data;

@Data
public class ChatResponse {
    private String response;
    private String sessionId;
    private int conversationLength;
    private long timestamp;
    private String model;

    public ChatResponse() {}

    public ChatResponse(String response, String sessionId, int conversationLength) {
        this.response = response;
        this.sessionId = sessionId;
        this.conversationLength = conversationLength;
        this.timestamp = System.currentTimeMillis();
    }

    public ChatResponse(String response, String sessionId, int conversationLength, String model) {
        this.response = response;
        this.sessionId = sessionId;
        this.conversationLength = conversationLength;
        this.timestamp = System.currentTimeMillis();
        this.model = model;
    }
}