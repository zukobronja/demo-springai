package com.blakchorizon.springai.demo.demo_springai.service;

import com.blakchorizon.springai.demo.demo_springai.model.ChatRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ChatService {
    
    private static final Logger logger = LoggerFactory.getLogger(ChatService.class);
    
    @Value("${spring.ai.openai.api-key}")
    private String litellmApiKey;
    
    @Value("${spring.ai.openai.base-url}")
    private String litellmBaseUrl;
    
    private final Map<String, List<String>> conversationHistory;
    private final ObjectMapper objectMapper;
    
    public ChatService() {
        this.conversationHistory = new ConcurrentHashMap<>();
        this.objectMapper = new ObjectMapper();
    }
    
    public String chat(String sessionId, String userMessage, String model) {
        try {
            // Get or create conversation history for this session
            List<String> messages = conversationHistory.computeIfAbsent(sessionId, k -> new ArrayList<>());
            
            // Build messages array for the API
            List<Map<String, String>> apiMessages = new ArrayList<>();
            
            // Add system message
            apiMessages.add(Map.of(
                "role", "system", 
                "content", "You are a helpful AI assistant. Be friendly, informative, and concise in your responses."
            ));
            
            // Add conversation history
            for (int i = 0; i < messages.size(); i++) {
                if (i % 2 == 0) {
                    apiMessages.add(Map.of("role", "user", "content", messages.get(i)));
                } else {
                    apiMessages.add(Map.of("role", "assistant", "content", messages.get(i)));
                }
            }
            
            // Add current user message
            apiMessages.add(Map.of("role", "user", "content", userMessage));
            
            // Make API call to LiteLLM
            String response = callLiteLLMAPI(apiMessages, model, false);
            
            // Add both user message and assistant response to history
            messages.add(userMessage);
            messages.add(response);
            
            // Limit conversation history to prevent token overflow (keep last 20 messages - 10 pairs)
            if (messages.size() > 20) {
                messages.subList(0, messages.size() - 20).clear();
            }
            
            return response;
            
        } catch (Exception e) {
            logger.error("Error in chat: ", e);
            return "I apologize, but I encountered an error processing your message. Please try again.";
        }
    }
    
    public SseEmitter chatStream(String sessionId, String userMessage, String model) {
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        
        try {
            // Get or create conversation history for this session
            List<String> messages = conversationHistory.computeIfAbsent(sessionId, k -> new ArrayList<>());
            
            // Build messages array for the API
            List<Map<String, String>> apiMessages = new ArrayList<>();
            
            // Add system message
            apiMessages.add(Map.of(
                "role", "system", 
                "content", "You are a helpful AI assistant. Be friendly, informative, and concise in your responses."
            ));
            
            // Add conversation history
            for (int i = 0; i < messages.size(); i++) {
                if (i % 2 == 0) {
                    apiMessages.add(Map.of("role", "user", "content", messages.get(i)));
                } else {
                    apiMessages.add(Map.of("role", "assistant", "content", messages.get(i)));
                }
            }
            
            // Add current user message
            apiMessages.add(Map.of("role", "user", "content", userMessage));
            
            // Start streaming in a separate thread
            Thread.startVirtualThread(() -> {
                try {
                    String fullResponse = streamLiteLLMResponse(apiMessages, model, emitter);
                    
                    // Add to conversation history
                    messages.add(userMessage);
                    messages.add(fullResponse);
                    
                    // Limit conversation history
                    if (messages.size() > 20) {
                        messages.subList(0, messages.size() - 20).clear();
                    }
                    
                    emitter.complete();
                } catch (Exception e) {
                    logger.error("Error in streaming chat: ", e);
                    try {
                        emitter.send(SseEmitter.event().name("error").data("Error: " + e.getMessage()));
                        emitter.complete();
                    } catch (Exception ex) {
                        logger.error("Error sending error message: ", ex);
                    }
                }
            });
            
        } catch (Exception e) {
            logger.error("Error setting up streaming chat: ", e);
            emitter.completeWithError(e);
        }
        
        return emitter;
    }
    
    public String simpleChat(String message, String model) {
        try {
            List<Map<String, String>> apiMessages = List.of(
                Map.of("role", "user", "content", message)
            );
            return callLiteLLMAPI(apiMessages, model, false);
        } catch (Exception e) {
            logger.error("Error in simple chat: ", e);
            return "I apologize, but I encountered an error. Please try again.";
        }
    }
    
    private String callLiteLLMAPI(List<Map<String, String>> messages, String model, boolean stream) throws Exception {
        URL url = new URL(litellmBaseUrl + "/chat/completions");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Authorization", "Bearer " + litellmApiKey);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);
        
        // Build request body
        Map<String, Object> requestBody = Map.of(
            "model", model,
            "messages", messages,
            "stream", stream,
            "max_tokens", 1000,
            "temperature", 0.7
        );
        
        String requestJson = objectMapper.writeValueAsString(requestBody);
        
        // Send request
        connection.getOutputStream().write(requestJson.getBytes(StandardCharsets.UTF_8));
        
        // Read response
        BufferedReader reader = new BufferedReader(
            new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)
        );
        
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            response.append(line);
        }
        
        reader.close();
        connection.disconnect();
        
        // Parse response
        JsonNode jsonResponse = objectMapper.readTree(response.toString());
        return jsonResponse.get("choices").get(0).get("message").get("content").asText();
    }
    
    private String streamLiteLLMResponse(List<Map<String, String>> messages, String model, SseEmitter emitter) throws Exception {
        URL url = new URL(litellmBaseUrl + "/chat/completions");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Authorization", "Bearer " + litellmApiKey);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);
        
        // Build request body for streaming
        Map<String, Object> requestBody = Map.of(
            "model", model,
            "messages", messages,
            "stream", true,
            "max_tokens", 1000,
            "temperature", 0.7
        );
        
        String requestJson = objectMapper.writeValueAsString(requestBody);
        
        // Send request
        connection.getOutputStream().write(requestJson.getBytes(StandardCharsets.UTF_8));
        
        // Read streaming response
        BufferedReader reader = new BufferedReader(
            new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)
        );
        
        StringBuilder fullResponse = new StringBuilder();
        String line;
        
        while ((line = reader.readLine()) != null) {
            if (line.startsWith("data: ")) {
                String data = line.substring(6);
                
                if ("[DONE]".equals(data)) {
                    break;
                }
                
                try {
                    JsonNode jsonChunk = objectMapper.readTree(data);
                    JsonNode choices = jsonChunk.get("choices");
                    
                    if (choices != null && choices.size() > 0) {
                        JsonNode delta = choices.get(0).get("delta");
                        if (delta != null && delta.has("content")) {
                            String content = delta.get("content").asText();
                            fullResponse.append(content);
                            
                            // Send chunk to client
                            emitter.send(SseEmitter.event().name("chunk").data(content));
                        }
                    }
                } catch (Exception e) {
                    logger.warn("Error parsing streaming chunk: {}", e.getMessage());
                }
            }
        }
        
        reader.close();
        connection.disconnect();
        
        return fullResponse.toString();
    }
    
    public void clearConversation(String sessionId) {
        conversationHistory.remove(sessionId);
    }
    
    public int getConversationLength(String sessionId) {
        List<String> messages = conversationHistory.get(sessionId);
        return messages != null ? messages.size() / 2 : 0;
    }
}