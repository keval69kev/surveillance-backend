package com.example.surveillance_backend.persistence;

import com.surveillance.contracts.entity.CameraEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Read/write access to the shared {@code camera} table. The gateway owns camera management
 * (the Admin UI); streamprocess reconciles its processors against the same table.
 * The table schema is created by streamprocess (ddl-auto=update).
 */
public interface CameraRepository extends JpaRepository<CameraEntity, String> {

    List<CameraEntity> findAllByOrderByCreatedAtAsc();
}
