package com.gateway.repository;

import com.gateway.entity.Channel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChannelRepository extends JpaRepository<Channel, Long> {

    List<Channel> findByStatus(Integer status);

    List<Channel> findByStatusAndGroup(Integer status, String group);

    List<Channel> findByType(Integer type);

    List<Channel> findByStatusAndType(Integer status, Integer type);

    List<Channel> findByTag(String tag);
}
