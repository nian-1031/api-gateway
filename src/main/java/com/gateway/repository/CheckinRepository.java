package com.gateway.repository;

import com.gateway.entity.Checkin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CheckinRepository extends JpaRepository<Checkin, Long> {
    @Query("SELECT MAX(c.checkinAt) FROM Checkin c WHERE c.userId = ?1")
    Optional<Long> findLastCheckinTime(Long userId);

    @Query("SELECT COUNT(c) FROM Checkin c WHERE c.userId = ?1")
    long countByUserId(Long userId);
}
