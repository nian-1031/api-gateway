package com.gateway.service;

import com.gateway.entity.Channel;
import com.gateway.repository.ChannelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ChannelService {

    private final ChannelRepository channelRepository;

    public ChannelService(ChannelRepository channelRepository) {
        this.channelRepository = channelRepository;
    }

    public List<Channel> listAll() {
        return channelRepository.findAll();
    }

    public List<Channel> listEnabled() {
        return channelRepository.findByStatus(1);
    }

    public Optional<Channel> findById(Long id) {
        return channelRepository.findById(id);
    }

    @Transactional
    public Channel create(Channel channel) {
        if (channel.getCreatedAt() == null || channel.getCreatedAt() == 0) {
            channel.setCreatedAt(System.currentTimeMillis());
        }
        return channelRepository.save(channel);
    }

    @Transactional
    public Channel update(Channel channel) {
        return channelRepository.save(channel);
    }

    @Transactional
    public void delete(Long id) {
        channelRepository.deleteById(id);
    }

    @Transactional
    public void updateUsedQuota(Long channelId, long quota) {
        channelRepository.findById(channelId).ifPresent(c -> {
            c.setUsedQuota(c.getUsedQuota() + quota);
            channelRepository.save(c);
        });
    }
}
