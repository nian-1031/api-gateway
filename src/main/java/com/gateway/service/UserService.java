package com.gateway.service;

import com.gateway.dto.request.LoginRequest;
import com.gateway.dto.request.RegisterRequest;
import com.gateway.entity.Setup;
import com.gateway.entity.User;
import com.gateway.repository.SetupRepository;
import com.gateway.repository.UserRepository;
import com.gateway.security.SessionAuthFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final SetupRepository setupRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, SetupRepository setupRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.setupRepository = setupRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean isSetup() {
        return userRepository.countByRole(0) > 0;
    }

    public boolean isUsernameTaken(String username) {
        return userRepository.existsByUsername(username);
    }

    @Transactional
    public User setupRoot(String username, String password) {
        if (isSetup()) {
            throw new RuntimeException("System already initialized");
        }
        User root = User.builder()
            .username(username)
            .password(passwordEncoder.encode(password))
            .role(0) // root
            .status(1)
            .quota(0L)
            .group("default")
            .createdAt(System.currentTimeMillis())
            .build();
        root = userRepository.save(root);

        Setup setup = Setup.builder()
            .version("0.1.0")
            .initializedAt(System.currentTimeMillis())
            .build();
        setupRepository.save(setup);

        return root;
    }

    @Transactional
    public User register(RegisterRequest req) {
        if (userRepository.existsByUsername(req.getUsername())) {
            throw new RuntimeException("Username already exists");
        }
        if (req.getEmail() != null && userRepository.existsByEmail(req.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        User user = User.builder()
            .username(req.getUsername())
            .password(passwordEncoder.encode(req.getPassword()))
            .email(req.getEmail())
            .role(2) // regular user
            .status(1)
            .quota(0L)
            .group("default")
            .affCode(generateAffCode())
            .createdAt(System.currentTimeMillis())
            .build();

        User saved = userRepository.save(user);

        // Affiliate: link inviter and reward
        if (req.getAffCode() != null && !req.getAffCode().isBlank()) {
            userRepository.findByAffCode(req.getAffCode()).ifPresent(inviter -> {
                saved.setInviterId(inviter.getId());
                userRepository.save(saved);

                int reward = 500;
                inviter.setAffCount(inviter.getAffCount() + 1);
                inviter.setAffQuota(inviter.getAffQuota() + reward);
                inviter.setQuota(inviter.getQuota() + reward);
                userRepository.save(inviter);
            });
        }

        return saved;
    }

    /**
     * Validate credentials only — does NOT create a session.
     * Caller is responsible for session management (used by 2FA flow).
     */
    public User authenticate(LoginRequest req) {
        User user = userRepository.findByUsername(req.getUsername())
            .orElseThrow(() -> new RuntimeException("Invalid username or password"));

        if (user.getStatus() == 0) {
            throw new RuntimeException("Account disabled");
        }

        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid username or password");
        }

        return user;
    }

    public User login(LoginRequest req, HttpServletRequest httpReq) {
        User user = authenticate(req);

        user.setLastLoginAt(System.currentTimeMillis());
        user = userRepository.save(user);

        HttpSession session = httpReq.getSession(true);
        session.setAttribute(SessionAuthFilter.SESSION_USER_KEY, user);

        return user;
    }

    public void logout(HttpServletRequest httpReq) {
        HttpSession session = httpReq.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    public User update(User user) {
        if (user.getPassword() == null) {
            userRepository.findById(user.getId()).ifPresent(existing -> user.setPassword(existing.getPassword()));
        }
        return userRepository.save(user);
    }

    private String generateAffCode() {
        byte[] bytes = new byte[6];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes).substring(0, 8);
    }
}
