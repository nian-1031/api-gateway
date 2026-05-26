package com.gateway.service;

import com.gateway.entity.Token;
import com.gateway.entity.User;
import com.gateway.repository.TokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class TokenService {

    private static final String TOKEN_PREFIX = "sk-";
    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int KEY_LENGTH = 48;
    private final SecureRandom random = new SecureRandom();

    private final TokenRepository tokenRepository;

    public TokenService(TokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    public List<Token> listByUser(Long userId) {
        return tokenRepository.findByUserIdAndDeletedAtIsNull(userId);
    }

    public Optional<Token> findById(Long id) {
        return tokenRepository.findById(id);
    }

    public Optional<Token> findByKey(String key) {
        return tokenRepository.findByKey(key);
    }

    @Transactional
    public Token create(User user, String name, Long remainQuota, Long expiredAt) {
        String key = generateUniqueKey();
        Token token = Token.builder()
            .userId(user.getId())
            .key(key)
            .name(name != null ? name : "Default")
            .status(1)
            .remainQuota(remainQuota != null ? remainQuota : 0L)
            .unlimitedQuota(remainQuota == null || remainQuota == -1)
            .expiredAt(expiredAt != null ? expiredAt : -1L)
            .build();
        return tokenRepository.save(token);
    }

    @Transactional
    public Token update(Token token) {
        return tokenRepository.save(token);
    }

    @Transactional
    public void delete(Long id, User user) {
        tokenRepository.findById(id).ifPresent(token -> {
            if (token.getUserId().equals(user.getId())) {
                token.setDeletedAt(LocalDateTime.now());
                tokenRepository.save(token);
            }
        });
    }

    public Token validateToken(String key) {
        Optional<Token> tokenOpt = tokenRepository.findByKey(key);
        if (tokenOpt.isEmpty()) {
            throw new RuntimeException("Invalid token");
        }
        Token token = tokenOpt.get();
        if (token.getStatus() != 1) {
            throw new RuntimeException("Token disabled or exhausted");
        }
        if (token.getExpiredAt() != -1 && token.getExpiredAt() < System.currentTimeMillis() / 1000) {
            throw new RuntimeException("Token expired");
        }
        return token;
    }

    private String generateUniqueKey() {
        String key;
        do {
            key = generateKey();
        } while (tokenRepository.existsByKey(key));
        return key;
    }

    private String generateKey() {
        StringBuilder sb = new StringBuilder(TOKEN_PREFIX);
        for (int i = 0; i < KEY_LENGTH; i++) {
            sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return sb.toString();
    }
}
