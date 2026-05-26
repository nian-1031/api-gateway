package com.gateway.relay.adaptor.ollama;

import com.gateway.entity.Channel;
import com.gateway.relay.adaptor.Adaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class OllamaAdaptor implements Adaptor {

    @Override
    public String getRequestUrl(Channel channel, String path) {
        String base = channel.getBaseUrl();
        if (base == null || base.isBlank()) {
            base = "http://localhost:11434";
        }
        base = base.replaceAll("/+$", "");
        // Map OpenAI paths to Ollama native paths
        if (path.endsWith("/chat/completions") || path.endsWith("/completions")) {
            return base + "/api/chat";
        }
        return base + path;
    }

    @Override
    public void setupRequestHeaders(HttpHeaders headers, Channel channel) {
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> convertRequest(Map<String, Object> openAiBody, Channel channel) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", openAiBody.getOrDefault("model", "llama3"));

        List<Map<String, Object>> messages = (List<Map<String, Object>>) openAiBody.get("messages");
        if (messages != null && !messages.isEmpty()) {
            body.put("messages", messages);
        } else {
            body.put("prompt", openAiBody.getOrDefault("prompt", ""));
        }

        if (openAiBody.containsKey("stream")) {
            body.put("stream", openAiBody.get("stream"));
        }

        // Pass through common params
        for (String key : List.of("temperature", "top_p", "max_tokens", "options")) {
            if (openAiBody.containsKey(key)) body.put(key, openAiBody.get(key));
        }

        return body;
    }

    @Override
    public String getModelListUrl(Channel channel) {
        String base = channel.getBaseUrl();
        if (base == null || base.isBlank()) {
            base = "http://localhost:11434";
        }
        return base.replaceAll("/+$", "") + "/api/tags";
    }

    @Override
    public String getChannelType() {
        return "ollama";
    }
}
