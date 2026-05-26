package com.gateway.repository;

import com.gateway.entity.TopUp;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TopUpRepository extends JpaRepository<TopUp, Long> {
    Page<TopUp> findByUserIdOrderByCreateAtDesc(Long userId, Pageable pageable);
}
