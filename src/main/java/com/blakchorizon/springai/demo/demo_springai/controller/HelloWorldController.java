package com.blakchorizon.springai.demo.demo_springai.controller;

import com.blakchorizon.springai.demo.demo_springai.model.ChatRequest;
import com.blakchorizon.springai.demo.demo_springai.model.ChatResponse;
import com.blakchorizon.springai.demo.demo_springai.service.ChatService;
import com.blakchorizon.springai.demo.demo_springai.service.ModelService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class HelloWorldController {
    
    private final ChatService chatService;
    private final ModelService modelService;
    
    public HelloWorldController(ChatService chatService, ModelService modelService) {
        this.chatService = chatService;
        this.modelService = modelService;
    }
    
    @GetMapping("/models")
    public List<String> getAvailableModels() {
        return modelService.getAvailableModels();
    }
    
    @PostMapping("/models/refresh")
    public List<String> refreshModels() {
        modelService.refreshModels();
        return modelService.getAvailableModels();
    }
    
    @GetMapping("/hello")
    public String hello(@RequestParam(value = "model", required = false) String model) {
        if (model == null) {
            model = modelService.getDefaultModel();
        }
        return chatService.simpleChat("Say hello world in a creative way!", model);
    }
    
    @GetMapping("/chat")
    public String simpleChat(@RequestParam(value = "message", defaultValue = "Hello World") String message,
                            @RequestParam(value = "model", required = false) String model) {
        if (model == null) {
            model = modelService.getDefaultModel();
        }
        return chatService.simpleChat(message, model);
    }
    
    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        String sessionId = request.getSessionId() != null ? request.getSessionId() : UUID.randomUUID().toString();
        String model = request.getModel() != null ? request.getModel() : modelService.getDefaultModel();
        
        String response = chatService.chat(sessionId, request.getMessage(), model);
        int conversationLength = chatService.getConversationLength(sessionId);
        
        return new ChatResponse(response, sessionId, conversationLength, model);
    }
    
    @PostMapping("/chat/conversation")
    public ChatResponse chatWithSession(@RequestParam String message, 
                                       @RequestParam(required = false) String sessionId,
                                       @RequestParam(required = false) String model) {
        if (sessionId == null) {
            sessionId = UUID.randomUUID().toString();
        }
        if (model == null) {
            model = modelService.getDefaultModel();
        }
        
        String response = chatService.chat(sessionId, message, model);
        int conversationLength = chatService.getConversationLength(sessionId);
        
        return new ChatResponse(response, sessionId, conversationLength, model);
    }
    
    @PostMapping("/chat/stream")
    public SseEmitter chatStream(@RequestBody ChatRequest request) {
        String sessionId = request.getSessionId() != null ? request.getSessionId() : UUID.randomUUID().toString();
        String model = request.getModel() != null ? request.getModel() : modelService.getDefaultModel();
        
        return chatService.chatStream(sessionId, request.getMessage(), model);
    }
    
    @PostMapping("/chat/conversation/stream")
    public SseEmitter chatStreamWithSession(@RequestParam String message,
                                           @RequestParam(required = false) String sessionId,
                                           @RequestParam(required = false) String model) {
        if (sessionId == null) {
            sessionId = UUID.randomUUID().toString();
        }
        if (model == null) {
            model = modelService.getDefaultModel();
        }
        
        return chatService.chatStream(sessionId, message, model);
    }
    
    @DeleteMapping("/chat/conversation/{sessionId}")
    public String clearConversation(@PathVariable String sessionId) {
        chatService.clearConversation(sessionId);
        return "Conversation cleared for session: " + sessionId;
    }
    
    @GetMapping("/chat/conversation/{sessionId}/length")
    public int getConversationLength(@PathVariable String sessionId) {
        return chatService.getConversationLength(sessionId);
    }
    
    @GetMapping("/")
    public String home() {
        return """
            Welcome to Spring AI Chat Application with LiteLLM!
            
            Available endpoints:
            - GET  /api/models - Get available models from LiteLLM
            - POST /api/models/refresh - Refresh model list
            - GET  /api/hello?model=... - Creative hello message
            - GET  /api/chat?message=...&model=... - Simple chat (no memory)
            - POST /api/chat - Advanced chat with conversation history
            - POST /api/chat/stream - Streaming chat with conversation history
            - POST /api/chat/conversation?message=...&sessionId=...&model=... - Chat with session management
            - POST /api/chat/conversation/stream - Streaming chat with session management
            - DELETE /api/chat/conversation/{sessionId} - Clear conversation
            - GET  /api/chat/conversation/{sessionId}/length - Get conversation length
            """;
    }
}