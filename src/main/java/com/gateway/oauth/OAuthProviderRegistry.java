package com.gateway.oauth;

import com.gateway.entity.CustomOAuthProvider;
import com.gateway.repository.CustomOAuthProviderRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class OAuthProviderRegistry {

    private final CustomOAuthProviderRepository repository;
    private final Map<String, GenericOAuthProvider> providers = new ConcurrentHashMap<>();

    @Value("${gateway.server-address:http://localhost:3000}")
    private String serverAddress;

    public OAuthProviderRegistry(CustomOAuthProviderRepository repository) {
        this.repository = repository;
    }

    @PostConstruct
    public void loadProviders() {
        providers.clear();
        List<CustomOAuthProvider> configs = repository.findByEnabledTrue();
        for (CustomOAuthProvider config : configs) {
            providers.put(config.getSlug(), new GenericOAuthProvider(config, serverAddress));
        }
    }

    public GenericOAuthProvider getProvider(String slug) {
        return providers.get(slug);
    }

    public Collection<GenericOAuthProvider> getAllProviders() {
        return Collections.unmodifiableCollection(providers.values());
    }

    public void registerOrUpdate(CustomOAuthProvider config) {
        if (Boolean.TRUE.equals(config.getEnabled())) {
            providers.put(config.getSlug(), new GenericOAuthProvider(config, serverAddress));
        } else {
            providers.remove(config.getSlug());
        }
    }

    public void unregister(String slug) {
        providers.remove(slug);
    }

    public boolean isRegistered(String slug) {
        return providers.containsKey(slug);
    }
}
