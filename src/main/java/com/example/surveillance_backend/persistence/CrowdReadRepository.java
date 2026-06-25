package com.example.surveillance_backend.persistence;

import com.surveillance.contracts.entity.CrowdCountEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Read-only access to the crowd-count time series.
 */
public interface CrowdReadRepository extends JpaRepository<CrowdCountEntity, Long> {

    List<CrowdCountEntity> findByCameraIdAndTimestampBetweenOrderByTimestampAsc(String cameraId, long from, long to);

    CrowdCountEntity findTopByCameraIdOrderByTimestampDesc(String cameraId);
}
