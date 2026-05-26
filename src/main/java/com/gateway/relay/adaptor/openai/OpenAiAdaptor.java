package com.gateway.relay.adaptor.openai;

import com.gateway.entity.Channel;
import com.gateway.relay.adaptor.Adaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class OpenAiAdaptor implements Adaptor {

    @Override
    public String getRequestUrl(Channel channel, String path) {
        String baseUrl = channel.getBaseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://api.openai.com";
        }
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl + path;
    }

    @Override
    public void setupRequestHeaders(HttpHeaders headers, Channel channel) {
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(channel.getKey());
    }

    @Override
    public Map<String, Object> convertRequest(Map<String, Object> requestBody, Channel channel) {
        // OpenAI format is pass-through; apply model mapping if configured
        return requestBody;
    }

    @Override
    public String getModelListUrl(Channel channel) {
        String baseUrl = channel.getBaseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://api.openai.com";
        }
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl + "/v1/models";
    }

    @Override
    public String getChannelType() {
        return "openai";
    }
}
