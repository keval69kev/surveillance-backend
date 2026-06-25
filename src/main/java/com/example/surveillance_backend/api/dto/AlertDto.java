package com.example.surveillance_backend.api.dto;

import com.surveillance.contracts.entity.AlertEntity;

/**
 * Alert view for the UI, including a resolvable URL for the cropped object image.
 */
public record AlertDto(
        String id,
        String cameraId,
        String trackedId,
        String className,
        long firstSeen,
        long alertTime,
        float xMin,
        float yMin,
        float xMax,
        float yMax,
        String snapshotUrl,
        String status
) {
    public static AlertDto from(AlertEntity e, String snapshotBaseUrl) {
        String url = (e.getSnapshotKey() == null) ? null : snapshotBaseUrl + e.getSnapshotKey();
        return new AlertDto(
                e.getId(), e.getCameraId(), e.getTrackedId(), e.getClassName(),
                e.getFirstSeen(), e.getAlertTime(),
                e.getxMin(), e.getyMin(), e.getxMax(), e.getyMax(),
                url, e.getStatus());
    }
}
