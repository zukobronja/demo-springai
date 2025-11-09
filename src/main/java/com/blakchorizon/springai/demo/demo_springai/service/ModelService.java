package com.blakchorizon.springai.demo.demo_springai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import java.util.ArrayList;
import java.util.List;

@Service
public class ModelService {
    
    private static final Logger logger = LoggerFactory.getLogger(ModelService.class);
    
    @Value("${spring.ai.openai.api-key}")
    private String litellmApiKey;
    
    @Value("${spring.ai.openai.base-url}")
    private String litellmBaseUrl;
    
    @Value("${app.default-model}")
    private String defaultModel;

    @Value("${app.available-models:}")
    private String fallbackModels;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private List<String> cachedModels = null;

    public ModelService() {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }
    
    public List<String> getAvailableModels() {
        if (cachedModels != null) {
            return cachedModels;
        }
        
        try {
            // Query LiteLLM for available models
            String modelsUrl = litellmBaseUrl + "/models";
            
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + litellmApiKey);
            headers.set("Content-Type", "application/json");
            
            HttpEntity<String> entity = new HttpEntity<>(headers);
            
            ResponseEntity<String> response = restTemplate.exchange(
                modelsUrl, 
                HttpMethod.GET, 
                entity, 
                String.class
            );
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode jsonResponse = objectMapper.readTree(response.getBody());
                JsonNode dataArray = jsonResponse.get("data");
                
                List<String> models = new ArrayList<>();
                
                if (dataArray != null && dataArray.isArray()) {
                    for (JsonNode modelNode : dataArray) {
                        String modelId = modelNode.get("id").asText();
                        models.add(modelId);
                    }
                }
                
                cachedModels = models;
                logger.info("Successfully fetched {} models from LiteLLM", models.size());
                return models;
            }
            
        } catch (Exception e) {
            logger.warn("Failed to fetch models from LiteLLM: {}", e.getMessage());
        }
        
        // Fallback to default models if API call fails
        cachedModels = getDefaultModels();
        return cachedModels;
    }
    
    private List<String> getDefaultModels() {
        // Use configuration-based fallback models if available
        if (fallbackModels != null && !fallbackModels.isEmpty()) {
            String[] models = fallbackModels.split(",");
            List<String> modelList = new ArrayList<>();
            for (String model : models) {
                modelList.add(model.trim());
            }
            return modelList;
        }

        // Ultimate fallback if no configuration is provided
        return List.of(
            "gpt-4o-mini",
            "gpt-4o",
            "gpt-3.5-turbo"
        );
    }
    
    public String getDefaultModel() {
        return defaultModel;
    }
    
    public void refreshModels() {
        cachedModels = null;
        getAvailableModels();
    }
    
    public boolean isModelAvailable(String model) {
        return getAvailableModels().contains(model);
    }
}