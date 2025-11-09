package com.blakchorizon.springai.demo.demo_springai.model;

import lombok.Data;

@Data
public class ChatRequest {
    private String message;
    private String sessionId;
    private String model;
    
    public ChatRequest() {}
    
    public ChatRequest(String message, String sessionId) {
        this.message = message;
        this.sessionId = sessionId;
    }
    
    public ChatRequest(String message, String sessionId, String model) {
        this.message = message;
        this.sessionId = sessionId;
        this.model = model;
    }
}