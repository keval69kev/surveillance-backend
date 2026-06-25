package com.example.surveillance_backend.api.admin;

import com.example.surveillance_backend.persistence.CameraRepository;
import com.surveillance.contracts.entity.CameraEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * Camera management for the Admin UI. Cameras written here land in the shared {@code camera}
 * table; streamprocess picks up adds/edits/removes live (within its poll interval).
 *
 *   GET    /api/admin/cameras        — list all cameras (with toggles)
 *   POST   /api/admin/cameras        — add a camera
 *   PUT    /api/admin/cameras/{id}   — update (partial)
 *   DELETE /api/admin/cameras/{id}   — remove
 */
@RestController
@RequestMapping("/api/admin/cameras")
@CrossOrigin(origins = "*")
public class CameraAdminController {

    private final CameraRepository cameras;

    public CameraAdminController(CameraRepository cameras) {
        this.cameras = cameras;
    }

    @GetMapping
    public List<CameraEntity> list() {
        return cameras.findAllByOrderByCreatedAtAsc();
    }

    @PostMapping
    public CameraEntity create(@RequestBody CameraRequest req) {
        if (req.rtspUrl() == null || req.rtspUrl().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "rtspUrl is required");
        }
        String id = (req.id() != null && !req.id().isBlank()) ? req.id().trim() : generateId(req.label());
        if (cameras.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "camera id already exists: " + id);
        }
        long now = System.currentTimeMillis();
        CameraEntity e = new CameraEntity();
        e.setId(id);
        e.setLabel((req.label() != null && !req.label().isBlank()) ? req.label() : id);
        e.setRtspUrl(req.rtspUrl().trim());
        e.setMediaPath(req.mediaPath() != null ? req.mediaPath().trim() : null);
        e.setReidEnabled(Boolean.TRUE.equals(req.reidEnabled()));
        e.setCrowdEnabled(req.crowdEnabled() == null || req.crowdEnabled());
        e.setAbandonmentEnabled(req.abandonmentEnabled() == null || req.abandonmentEnabled());
        e.setEnabled(req.enabled() == null || req.enabled());
        e.setCreatedAt(now);
        e.setUpdatedAt(now);
        return cameras.save(e);
    }

    @PutMapping("/{id}")
    public CameraEntity update(@PathVariable String id, @RequestBody CameraRequest req) {
        CameraEntity e = cameras.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "camera not found: " + id));
        if (req.label() != null) e.setLabel(req.label());
        if (req.rtspUrl() != null && !req.rtspUrl().isBlank()) e.setRtspUrl(req.rtspUrl().trim());
        if (req.mediaPath() != null) e.setMediaPath(req.mediaPath().isBlank() ? null : req.mediaPath().trim());
        if (req.reidEnabled() != null) e.setReidEnabled(req.reidEnabled());
        if (req.crowdEnabled() != null) e.setCrowdEnabled(req.crowdEnabled());
        if (req.abandonmentEnabled() != null) e.setAbandonmentEnabled(req.abandonmentEnabled());
        if (req.enabled() != null) e.setEnabled(req.enabled());
        e.setUpdatedAt(System.currentTimeMillis());
        return cameras.save(e);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        if (!cameras.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        cameras.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    /** Slug from the label plus a short suffix, or a random id if there's no usable label. */
    private String generateId(String label) {
        String base = (label == null) ? "" : label.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        String suffix = UUID.randomUUID().toString().substring(0, 4);
        return (base.isBlank() ? "cam" : base) + "-" + suffix;
    }
}
