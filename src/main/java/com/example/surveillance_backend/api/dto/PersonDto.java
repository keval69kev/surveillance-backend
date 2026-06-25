package com.example.surveillance_backend.api.dto;

/**
 * A person summary for the People list: the emergent global id, when they were first/last
 * seen across all cameras, how many sightings, and a representative thumbnail.
 */
public record PersonDto(
        String personId,
        long firstSeen,
        long lastSeen,
        int sightingCount,
        String thumbnailUrl
) {
}
