package com.gateway.relay.adaptor;

import com.gateway.entity.Channel;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

import java.util.Map;

public interface Adaptor {

    /** Build the upstream request URL from channel config */
    String getRequestUrl(Channel channel, String path);

    /** Set headers required by the upstream provider */
    void setupRequestHeaders(HttpHeaders headers, Channel channel);

    /** Optionally transform the request body before sending to upstream */
    Map<String, Object> convertRequest(Map<String, Object> requestBody, Channel channel);

    /** Get list of available models from the upstream */
    String getModelListUrl(Channel channel);

    /** Friendly name for logging */
    String getChannelType();
}
