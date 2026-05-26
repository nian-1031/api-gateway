package com.gateway.repository;

import com.gateway.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByAccessToken(String accessToken);

    Optional<User> findByAffCode(String affCode);

    Optional<User> findByGithubId(String githubId);

    Optional<User> findByWechatId(String wechatId);

    List<User> findByInviterId(Long inviterId);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    long countByRole(Integer role);

    Page<User> findByUsernameContainingOrEmailContaining(String username, String email, Pageable pageable);
}
