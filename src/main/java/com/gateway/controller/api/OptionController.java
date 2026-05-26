package com.gateway.controller.api;

import com.gateway.dto.response.ApiResponse;
import com.gateway.entity.Option;
import com.gateway.entity.User;
import com.gateway.repository.OptionRepository;
import com.gateway.security.SessionAuthFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/option")
public class OptionController {

    private final OptionRepository optionRepository;

    public OptionController(OptionRepository optionRepository) {
        this.optionRepository = optionRepository;
    }

    @GetMapping
    public ApiResponse<List<Option>> list(HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null || user.getRole() > 1) return ApiResponse.fail("Admin required");
        return ApiResponse.ok(optionRepository.findAll());
    }

    @PutMapping
    public ApiResponse<Void> update(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null || user.getRole() != 0) return ApiResponse.fail("Root required");

        for (Map.Entry<String, Object> entry : body.entrySet()) {
            Option option = optionRepository.findById(entry.getKey())
                .orElse(Option.builder().key(entry.getKey()).build());
            option.setValue(String.valueOf(entry.getValue()));
            optionRepository.save(option);
        }
        return ApiResponse.ok(null);
    }
}
