package com.gateway.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gateway.entity.Option;
import com.gateway.repository.OptionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PricingService {

    private static final Logger log = LoggerFactory.getLogger(PricingService.class);
    private static final String KEY = "ModelPricing";

    private final OptionRepository optionRepository;
    private final ObjectMapper objectMapper;

    public PricingService(OptionRepository optionRepository, ObjectMapper objectMapper) {
        this.optionRepository = optionRepository;
        this.objectMapper = objectMapper;
    }

    public record ModelPrice(double prompt, double completion) {}

    /**
     * Calculate quota cost for a request based on model pricing.
     * Returns the total quota units to deduct.
     */
    public int calculateCost(String modelName, int promptTokens, int completionTokens) {
        ModelPrice price = getPrice(modelName);
        // Price is per-1000-tokens; calculate total cost
        double cost = (promptTokens / 1000.0) * price.prompt + (completionTokens / 1000.0) * price.completion;
        // Minimum 1 quota per request
        return Math.max(1, (int) Math.round(cost));
    }

    public ModelPrice getPrice(String modelName) {
        Map<String, ModelPrice> pricing = loadPricing();
        if (pricing.containsKey(modelName)) {
            return pricing.get(modelName);
        }
        // Try prefix match (e.g., "gpt-4o" matches "gpt-4")
        for (Map.Entry<String, ModelPrice> entry : pricing.entrySet()) {
            if (!"default".equals(entry.getKey()) && modelName.startsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return pricing.getOrDefault("default", new ModelPrice(1.0, 1.0));
    }

    public Map<String, ModelPrice> loadPricing() {
        try {
            Option opt = optionRepository.findById(KEY).orElse(null);
            if (opt != null && opt.getValue() != null && !opt.getValue().isBlank()) {
                return objectMapper.readValue(opt.getValue(), new TypeReference<Map<String, ModelPrice>>() {});
            }
        } catch (Exception e) {
            log.warn("Failed to parse model pricing: {}", e.getMessage());
        }
        return defaultPricing();
    }

    private Map<String, ModelPrice> defaultPricing() {
        Map<String, ModelPrice> p = new LinkedHashMap<>();
        p.put("gpt-4", new ModelPrice(30, 60));
        p.put("gpt-4o", new ModelPrice(2.5, 10));
        p.put("gpt-4-turbo", new ModelPrice(10, 30));
        p.put("gpt-3.5-turbo", new ModelPrice(0.5, 1.5));
        p.put("claude-3-opus", new ModelPrice(15, 75));
        p.put("claude-3-5-sonnet", new ModelPrice(3, 15));
        p.put("claude-3-haiku", new ModelPrice(0.25, 1.25));
        p.put("gemini-1.5-pro", new ModelPrice(1.25, 5));
        p.put("gemini-1.5-flash", new ModelPrice(0.075, 0.3));
        p.put("deepseek-chat", new ModelPrice(0.14, 0.28));
        p.put("default", new ModelPrice(1, 1));
        return p;
    }
}
