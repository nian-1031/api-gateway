package com.gateway.controller.relay;

import com.gateway.entity.Channel;
import com.gateway.entity.Token;
import com.gateway.entity.User;
import com.gateway.repository.UserRepository;
import com.gateway.security.TokenAuthFilter;
import com.gateway.service.ChannelService;
import com.gateway.service.RelayService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.util.*;

@RestController
public class RelayController {

    private final RelayService relayService;
    private final UserRepository userRepository;
    private final ChannelService channelService;

    public RelayController(RelayService relayService, UserRepository userRepository,
                           ChannelService channelService) {
        this.relayService = relayService;
        this.userRepository = userRepository;
        this.channelService = channelService;
    }

    @PostMapping("/v1/chat/completions")
    public Object chatCompletions(@RequestBody Map<String, Object> body,
                                  HttpServletRequest request,
                                  HttpServletResponse response) throws IOException {
        Token token = TokenAuthFilter.getCurrentToken(request);
        if (token == null) {
            return ResponseEntity.status(401)
                .body("{\"error\":{\"message\":\"Invalid or missing API token\"}}");
        }

        User user = userRepository.findById(token.getUserId()).orElse(null);
        if (user == null || user.getStatus() == 0) {
            return ResponseEntity.status(401)
                .body("{\"error\":{\"message\":\"User not found or disabled\"}}");
        }

        String ip = request.getRemoteAddr();

        boolean stream = body.get("stream") instanceof Boolean b && b;
        if (stream) {
            response.setContentType("text/event-stream");
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Cache-Control", "no-cache");
            response.setHeader("Connection", "keep-alive");
            StreamingResponseBody streamBody = out ->
                relayService.relayChatCompletionStream(body, token, user, ip, out);
            streamBody.writeTo(response.getOutputStream());
            response.getOutputStream().flush();
            return null;
        }

        return relayService.relayChatCompletion(body, token, user, ip);
    }

    @PostMapping("/v1/completions")
    public Object completions(@RequestBody Map<String, Object> body,
                               HttpServletRequest request,
                               HttpServletResponse response) throws IOException {
        return chatCompletions(body, request, response);
    }

    @GetMapping("/v1/models")
    public ResponseEntity<String> listModels(HttpServletRequest request) {
        Token token = TokenAuthFilter.getCurrentToken(request);
        if (token == null) {
            return ResponseEntity.status(401)
                .body("{\"error\":{\"message\":\"Invalid or missing API token\"}}");
        }
        // Aggregate models from all enabled channels
        Set<String> modelIds = new LinkedHashSet<>();
        for (Channel ch : channelService.listEnabled()) {
            String models = ch.getModels();
            if (models != null && !models.isBlank()) {
                for (String m : models.split(",")) {
                    String trimmed = m.trim();
                    if (!trimmed.isEmpty()) modelIds.add(trimmed);
                }
            }
        }
        // Fallback to defaults if no models configured
        if (modelIds.isEmpty()) {
            modelIds.addAll(List.of("gpt-3.5-turbo", "gpt-4", "gpt-4o"));
        }

        StringBuilder sb = new StringBuilder("{\"object\":\"list\",\"data\":[");
        boolean first = true;
        for (String id : modelIds) {
            if (!first) sb.append(",");
            sb.append("{\"id\":\"").append(id).append("\",\"object\":\"model\"}");
            first = false;
        }
        sb.append("]}");
        return ResponseEntity.ok(sb.toString());
    }
}
