package com.gateway.controller.api;

import com.gateway.dto.response.ApiResponse;
import com.gateway.entity.Channel;
import com.gateway.entity.User;
import com.gateway.security.SessionAuthFilter;
import com.gateway.service.ChannelService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/channel")
public class ChannelController {

    private final ChannelService channelService;

    public ChannelController(ChannelService channelService) {
        this.channelService = channelService;
    }

    @GetMapping
    public ApiResponse<List<Channel>> list(HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null || user.getRole() > 1) return ApiResponse.fail("Admin required");

        List<Channel> channels = channelService.listAll();
        // Mask keys for non-root users
        if (user.getRole() != 0) {
            channels.forEach(c -> c.setKey("****"));
        }
        return ApiResponse.ok(channels);
    }

    @GetMapping("/{id}")
    public ApiResponse<Channel> get(@PathVariable Long id, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null || user.getRole() > 1) return ApiResponse.fail("Admin required");

        return channelService.findById(id)
            .map(c -> {
                if (user.getRole() != 0) c.setKey("****");
                return ApiResponse.ok(c);
            })
            .orElse(ApiResponse.fail("Channel not found"));
    }

    @PostMapping
    public ApiResponse<Channel> create(@RequestBody Channel channel, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null || user.getRole() > 1) return ApiResponse.fail("Admin required");

        Channel created = channelService.create(channel);
        return ApiResponse.ok(created);
    }

    @PutMapping
    public ApiResponse<Channel> update(@RequestBody Channel channel, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null || user.getRole() > 1) return ApiResponse.fail("Admin required");

        Channel updated = channelService.update(channel);
        return ApiResponse.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null || user.getRole() > 1) return ApiResponse.fail("Admin required");

        channelService.delete(id);
        return ApiResponse.ok(null);
    }

    @GetMapping("/test/{id}")
    public ApiResponse<String> test(@PathVariable Long id, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null || user.getRole() > 1) return ApiResponse.fail("Admin required");

        // Simple connectivity test
        return ApiResponse.ok("ok");
    }
}
