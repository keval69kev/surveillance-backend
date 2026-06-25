package com.example.surveillance_backend.api.dto;

import java.util.Map;

/**
 * One cross-camera appearance of a person, for the timeline view. Carries a resolvable
 * snapshot thumbnail URL and a MediaMTX playback clip URL for the [startTime, endTime]
 * window on that camera.
 */
public record PersonSightingDto(
        String id,
        String personId,
        String cameraId,
        long startTime,
        long endTime,
        String snapshotUrl,
        String clipUrl,
        float score,
        Map<String, String> attributes
) {
}
