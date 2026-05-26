package com.gateway.controller.api;

import com.gateway.dto.response.ApiResponse;
import com.gateway.entity.ModelMeta;
import com.gateway.entity.User;
import com.gateway.repository.ModelMetaRepository;
import com.gateway.security.SessionAuthFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/model")
public class ModelMetaController {

    private final ModelMetaRepository modelMetaRepository;

    public ModelMetaController(ModelMetaRepository modelMetaRepository) {
        this.modelMetaRepository = modelMetaRepository;
    }

    // --- Public: list enabled models ---

    @GetMapping("/list")
    public ApiResponse<List<ModelMeta>> list(@RequestParam(required = false) String type) {
        List<ModelMeta> models;
        if (type != null && !type.isBlank()) {
            models = modelMetaRepository.findByTypeAndEnabledOrderBySortOrderDesc(type, 1);
        } else {
            models = modelMetaRepository.findByEnabledOrderBySortOrderDesc(1);
        }
        return ApiResponse.ok(models);
    }

    // --- Admin: list all (including disabled) ---

    @GetMapping
    public ApiResponse<List<ModelMeta>> listAll(HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");
        return ApiResponse.ok(modelMetaRepository.findAll());
    }

    // --- Admin: create ---

    @PostMapping
    public ApiResponse<ModelMeta> create(@RequestBody Map<String, Object> body,
                                          HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");

        String name = (String) body.get("name");
        if (name == null || name.isBlank()) return ApiResponse.fail("name required");

        if (modelMetaRepository.findByName(name).isPresent()) {
            return ApiResponse.fail("Model already exists");
        }

        ModelMeta m = ModelMeta.builder()
            .name(name)
            .displayName(body.getOrDefault("displayName", name).toString())
            .icon((String) body.getOrDefault("icon", ""))
            .description((String) body.getOrDefault("description", ""))
            .type(body.getOrDefault("type", "text").toString())
            .promptPrice(body.get("promptPrice") instanceof Number n ? n.doubleValue() : 1.0)
            .completionPrice(body.get("completionPrice") instanceof Number n ? n.doubleValue() : 1.0)
            .enabled(body.get("enabled") instanceof Number n ? n.intValue() : 1)
            .sortOrder(body.get("sortOrder") instanceof Number n ? n.intValue() : 0)
            .createdAt(System.currentTimeMillis())
            .build();
        return ApiResponse.ok(modelMetaRepository.save(m));
    }

    // --- Admin: update ---

    @PutMapping("/{id}")
    public ApiResponse<ModelMeta> update(@PathVariable Long id,
                                          @RequestBody Map<String, Object> body,
                                          HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");

        return modelMetaRepository.findById(id).map(m -> {
            if (body.containsKey("displayName")) m.setDisplayName((String) body.get("displayName"));
            if (body.containsKey("icon")) m.setIcon((String) body.get("icon"));
            if (body.containsKey("description")) m.setDescription((String) body.get("description"));
            if (body.containsKey("type")) m.setType((String) body.get("type"));
            if (body.containsKey("promptPrice")) m.setPromptPrice(((Number) body.get("promptPrice")).doubleValue());
            if (body.containsKey("completionPrice")) m.setCompletionPrice(((Number) body.get("completionPrice")).doubleValue());
            if (body.containsKey("enabled")) m.setEnabled(((Number) body.get("enabled")).intValue());
            if (body.containsKey("sortOrder")) m.setSortOrder(((Number) body.get("sortOrder")).intValue());
            return ApiResponse.ok(modelMetaRepository.save(m));
        }).orElse(ApiResponse.fail("Model not found"));
    }

    // --- Admin: delete ---

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");
        modelMetaRepository.deleteById(id);
        return ApiResponse.ok(null);
    }

    // --- Admin: batch sync from pricing ---

    @PostMapping("/sync-pricing")
    public ApiResponse<Integer> syncPricing(HttpServletRequest request) {
        User admin = SessionAuthFilter.getCurrentUser(request);
        if (admin == null || admin.getRole() > 1) return ApiResponse.fail("Admin required");

        // Update model pricing from the PricingService defaults
        // This simply returns the count of models that would be synced
        List<ModelMeta> all = modelMetaRepository.findAll();
        return ApiResponse.ok(all.size());
    }
}
