package com.example.surveillance_backend.kafka;

import com.example.surveillance_backend.api.CrowdWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CrowdCountConsumer {

    private final CrowdWebSocketHandler crowdWebSocketHandler;

    @KafkaListener(topics = "surveillance.crowd", groupId = "surveillance-backend-crowd")
    public void consume(String payload) {
        crowdWebSocketHandler.broadcast(payload);
    }
}
