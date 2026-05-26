package com.gateway.repository;

import com.gateway.entity.CustomOAuthProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomOAuthProviderRepository extends JpaRepository<CustomOAuthProvider, Long> {

    Optional<CustomOAuthProvider> findBySlug(String slug);

    List<CustomOAuthProvider> findByEnabledTrue();

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);
}
