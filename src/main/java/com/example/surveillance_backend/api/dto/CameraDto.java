package com.example.surveillance_backend.api.dto;

/**
 * A camera and its browser-playable stream URLs (served by the media server, not Java).
 */
public record CameraDto(
        String id,
        String label,
        String hlsUrl,
        String webrtcUrl
) {
}
