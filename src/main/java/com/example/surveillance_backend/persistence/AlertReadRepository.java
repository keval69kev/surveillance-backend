package com.example.surveillance_backend.persistence;

import com.surveillance.contracts.entity.AlertEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Read-only access to alerts. The gateway never writes; streamprocess is the writer.
 */
public interface AlertReadRepository extends JpaRepository<AlertEntity, String> {

    List<AlertEntity> findTop200ByOrderByAlertTimeDesc();

    List<AlertEntity> findByCameraIdAndAlertTimeBetweenOrderByAlertTimeDesc(String cameraId, long from, long to);

    List<AlertEntity> findByAlertTimeBetweenOrderByAlertTimeDesc(long from, long to);

    List<AlertEntity> findByCameraIdOrderByAlertTimeDesc(String cameraId);
}
