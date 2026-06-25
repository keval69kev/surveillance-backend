package com.example.surveillance_backend.api.admin;

/**
 * Create/update payload for a camera from the Admin UI. Booleans are nullable so PUT can be a
 * partial update; on create, null booleans fall back to sensible defaults.
 */
public record CameraRequest(
        String id,
        String label,
        String rtspUrl,
        String mediaPath,
        Boolean reidEnabled,
        Boolean crowdEnabled,
        Boolean abandonmentEnabled,
        Boolean enabled
) {
}
