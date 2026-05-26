package com.gateway.controller.api;

import com.gateway.dto.response.ApiResponse;
import com.gateway.entity.Checkin;
import com.gateway.entity.User;
import com.gateway.repository.CheckinRepository;
import com.gateway.repository.UserRepository;
import com.gateway.security.SessionAuthFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("/api/checkin")
public class CheckinController {

    private final CheckinRepository checkinRepository;
    private final UserRepository userRepository;

    public CheckinController(CheckinRepository checkinRepository,
                             UserRepository userRepository) {
        this.checkinRepository = checkinRepository;
        this.userRepository = userRepository;
    }

    @PostMapping
    @Transactional
    public ApiResponse<Map<String, Object>> checkin(HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        // Check if already checked in today
        if (hasCheckedInToday(user.getId())) {
            return ApiResponse.fail("今天已经签到过了");
        }

        // Random quota: 10-100
        int quota = ThreadLocalRandom.current().nextInt(10, 101);

        Checkin c = Checkin.builder()
            .userId(user.getId())
            .checkinAt(System.currentTimeMillis())
            .quota(quota)
            .build();
        checkinRepository.save(c);

        user.setQuota(user.getQuota() + quota);
        userRepository.save(user);

        return ApiResponse.ok(Map.of("quota", quota, "totalQuota", user.getQuota()));
    }

    @GetMapping("/status")
    public ApiResponse<Map<String, Object>> status(HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        boolean checkedIn = hasCheckedInToday(user.getId());
        long totalCheckins = checkinRepository.countByUserId(user.getId());

        return ApiResponse.ok(Map.of(
            "checkedInToday", checkedIn,
            "totalCheckins", totalCheckins
        ));
    }

    private boolean hasCheckedInToday(Long userId) {
        return checkinRepository.findLastCheckinTime(userId)
            .map(lastTime -> {
                LocalDate last = Instant.ofEpochMilli(lastTime)
                    .atZone(ZoneId.systemDefault()).toLocalDate();
                return last.equals(LocalDate.now());
            })
            .orElse(false);
    }
}
