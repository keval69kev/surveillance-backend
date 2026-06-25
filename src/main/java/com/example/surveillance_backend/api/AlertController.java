package com.example.surveillance_backend.api;

import com.example.surveillance_backend.api.dto.AlertDto;
import com.example.surveillance_backend.config.SurveillanceProperties;
import com.example.surveillance_backend.persistence.AlertReadRepository;
import com.surveillance.contracts.entity.AlertEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Alert history + detail. The detail carries a resolvable snapshot URL so the UI
 * can show the cropped image of the abandoned object.
 */
@RestController
@RequestMapping("/api/alerts")
@CrossOrigin(origins = "*")
public class AlertController {

    private final AlertReadRepository alerts;
    private final SurveillanceProperties props;

    public AlertController(AlertReadRepository alerts, SurveillanceProperties props) {
        this.alerts = alerts;
        this.props = props;
    }

    @GetMapping
    public List<AlertDto> list(@RequestParam(required = false) String camera,
                               @RequestParam(required = false) Long from,
                               @RequestParam(required = false) Long to) {
        String base = props.getSnapshot().getBaseUrl();
        List<AlertEntity> results;
        if (camera != null && from != null && to != null) {
            results = alerts.findByCameraIdAndAlertTimeBetweenOrderByAlertTimeDesc(camera, from, to);
        } else if (from != null && to != null) {
            results = alerts.findByAlertTimeBetweenOrderByAlertTimeDesc(from, to);
        } else if (camera != null) {
            results = alerts.findByCameraIdOrderByAlertTimeDesc(camera);
        } else {
            results = alerts.findTop200ByOrderByAlertTimeDesc();
        }
        return results.stream().map(e -> AlertDto.from(e, base)).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<AlertDto> get(@PathVariable String id) {
        return alerts.findById(id)
                .map(e -> ResponseEntity.ok(AlertDto.from(e, props.getSnapshot().getBaseUrl())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
