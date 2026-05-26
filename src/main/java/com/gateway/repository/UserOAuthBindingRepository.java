package com.gateway.repository;

import com.gateway.entity.UserOAuthBinding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserOAuthBindingRepository extends JpaRepository<UserOAuthBinding, Long> {

    List<UserOAuthBinding> findByUserId(Long userId);

    Optional<UserOAuthBinding> findByProviderIdAndProviderUserId(Long providerId, String providerUserId);

    Optional<UserOAuthBinding> findByUserIdAndProviderId(Long userId, Long providerId);

    long countByProviderId(Long providerId);

    void deleteByUserIdAndProviderId(Long userId, Long providerId);
}
