package com.example.surveillance_backend.kafka;

import com.example.surveillance_backend.api.AlertWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AlertEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(AlertEventConsumer.class);
    private final AlertWebSocketHandler alertWebSocketHandler;

    @KafkaListener(topics = "surveillance.alerts", groupId = "surveillance-backend-alerts")
    public void consumeAlert(String payload) {
        log.info("Received alert event from Kafka: {}", payload);
        alertWebSocketHandler.broadcastAlert(payload);
    }
}
