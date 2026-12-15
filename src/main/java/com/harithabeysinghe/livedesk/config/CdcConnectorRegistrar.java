package com.harithabeysinghe.livedesk.config;

import com.harithabeysinghe.livedesk.service.CdcConnectorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Registers the Debezium connector once the app is up. Kafka Connect can take a while to start, so this retries
 * in the background instead of blocking startup. Registration is idempotent (PUT), so restarts are safe.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CdcConnectorRegistrar {

    private static final int MAX_ATTEMPTS = 60;
    private static final long RETRY_DELAY_MS = 3_000;

    private final CdcConnectorService cdcConnectorService;
    private final LiveDeskProperties properties;

    @EventListener(ApplicationReadyEvent.class)
    public void registerConnector() {
        if (!properties.cdc().registerConnector()) {
            log.info("Connector registration disabled (CDC_REGISTER_CONNECTOR=false)");
            return;
        }
        Thread.ofVirtual().name("cdc-connector-registrar").start(() -> {
            for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
                if (cdcConnectorService.registerConnector()) {
                    return;
                }
                try {
                    Thread.sleep(RETRY_DELAY_MS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            log.error("Gave up registering the Debezium connector after {} attempts; check Kafka Connect at {}",
                    MAX_ATTEMPTS, properties.cdc().connectUrl());
        });
    }
}
