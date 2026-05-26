package com.gateway.controller.api;

import com.gateway.dto.response.ApiResponse;
import com.gateway.entity.Log;
import com.gateway.entity.User;
import com.gateway.repository.LogRepository;
import com.gateway.security.SessionAuthFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.*;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/log")
public class LogController {

    private final LogRepository logRepository;

    public LogController(LogRepository logRepository) {
        this.logRepository = logRepository;
    }

    @GetMapping
    public ApiResponse<Page<Log>> list(@RequestParam(defaultValue = "1") int page,
                                        @RequestParam(defaultValue = "20") int size,
                                        HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("id").descending());
        Page<Log> logs;
        if (user.getRole() <= 1) {
            logs = logRepository.findAll(pageable);
        } else {
            logs = logRepository.findByUserId(user.getId(), pageable);
        }
        return ApiResponse.ok(logs);
    }

    @GetMapping("/self")
    public ApiResponse<Page<Log>> self(@RequestParam(defaultValue = "1") int page,
                                        @RequestParam(defaultValue = "20") int size,
                                        HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("id").descending());
        return ApiResponse.ok(logRepository.findByUserId(user.getId(), pageable));
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats(HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        long totalLogs = user.getRole() <= 1 ? logRepository.count() : logRepository.countByUserId(user.getId());
        return ApiResponse.ok(Map.of(
            "totalLogs", totalLogs,
            "totalQuota", user.getUsedQuota()
        ));
    }

    @GetMapping("/trend")
    public ApiResponse<List<Map<String, Object>>> trend(@RequestParam(defaultValue = "30") int days,
                                                         HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        long end = System.currentTimeMillis();
        long start = end - days * 86400000L;

        List<Object[]> rows;
        if (user.getRole() <= 1) {
            rows = logRepository.dailyUsageRaw(start, end);
        } else {
            rows = logRepository.dailyUsageByUserRaw(user.getId(), start, end);
        }

        // Fill missing days with zeros
        java.time.LocalDate cursor = java.time.Instant.ofEpochMilli(start)
            .atZone(java.time.ZoneId.systemDefault()).toLocalDate();
        java.time.LocalDate endDate = java.time.Instant.ofEpochMilli(end)
            .atZone(java.time.ZoneId.systemDefault()).toLocalDate();

        java.util.Map<String, long[]> map = new java.util.LinkedHashMap<>();
        for (Object[] row : rows) {
            map.put((String) row[0], new long[]{(long) row[1], (long) row[2]});
        }

        java.util.List<Map<String, Object>> result = new java.util.ArrayList<>();
        while (!cursor.isAfter(endDate)) {
            String date = cursor.toString();
            long[] vals = map.getOrDefault(date, new long[]{0, 0});
            result.add(Map.of("date", date, "quota", vals[0], "count", vals[1]));
            cursor = cursor.plusDays(1);
        }
        return ApiResponse.ok(result);
    }

    @GetMapping("/{id}")
    public ApiResponse<?> detail(@PathVariable Long id, HttpServletRequest request) {
        User user = SessionAuthFilter.getCurrentUser(request);
        if (user == null) return ApiResponse.fail("Not logged in");

        Log lg = logRepository.findById(id).orElse(null);
        if (lg == null) return ApiResponse.fail("Log not found");

        // Non-admin can only view own logs
        if (user.getRole() > 1 && !lg.getUserId().equals(user.getId())) {
            return ApiResponse.fail("Access denied");
        }
        return ApiResponse.ok(lg);
    }
}
