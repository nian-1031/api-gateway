package com.gateway.repository;

import com.gateway.entity.Log;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LogRepository extends JpaRepository<Log, Long> {

    Page<Log> findByUserId(Long userId, Pageable pageable);

    Page<Log> findByTokenId(Long tokenId, Pageable pageable);

    List<Log> findByCreatedAtBetween(Long start, Long end);

    long countByUserId(Long userId);

    @Query("SELECT FUNCTION('DATE', FUNCTION('FROM_UNIXTIME', l.createdAt/1000)) as d, " +
           "SUM(l.quota) as q, COUNT(l) as c " +
           "FROM Log l WHERE l.createdAt BETWEEN ?1 AND ?2 " +
           "GROUP BY d ORDER BY d")
    List<Object[]> dailyUsageRaw(Long start, Long end);

    @Query("SELECT FUNCTION('DATE', FUNCTION('FROM_UNIXTIME', l.createdAt/1000)) as d, " +
           "SUM(l.quota) as q, COUNT(l) as c " +
           "FROM Log l WHERE l.userId = ?1 AND l.createdAt BETWEEN ?2 AND ?3 " +
           "GROUP BY d ORDER BY d")
    List<Object[]> dailyUsageByUserRaw(Long userId, Long start, Long end);
}
