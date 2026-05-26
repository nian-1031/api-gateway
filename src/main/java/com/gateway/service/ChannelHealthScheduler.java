package com.gateway.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class ChannelHealthScheduler {

    private static final Logger log = LoggerFactory.getLogger(ChannelHealthScheduler.class);
    private final RelayService relayService;

    public ChannelHealthScheduler(RelayService relayService) {
        this.relayService = relayService;
    }

    @Scheduled(fixedRate = 60_000) // every 60s
    public void checkDisabledChannels() {
        int recovered = relayService.healthCheck();
        if (recovered > 0) {
            log.info("Health check: {} channel(s) recovered", recovered);
        }
    }
}
