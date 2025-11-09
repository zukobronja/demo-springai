package com.blakchorizon.springai.demo.demo_springai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app")
public class LiteLLMConfig {
    
    private String defaultModel = "gpt-4o-mini";
    private String litellmApiKey;
    private String litellmBaseUrl;
    
    public String getDefaultModel() {
        return defaultModel;
    }
    
    public void setDefaultModel(String defaultModel) {
        this.defaultModel = defaultModel;
    }
    
    public String getLitellmApiKey() {
        return litellmApiKey;
    }
    
    public void setLitellmApiKey(String litellmApiKey) {
        this.litellmApiKey = litellmApiKey;
    }
    
    public String getLitellmBaseUrl() {
        return litellmBaseUrl;
    }
    
    public void setLitellmBaseUrl(String litellmBaseUrl) {
        this.litellmBaseUrl = litellmBaseUrl;
    }
}