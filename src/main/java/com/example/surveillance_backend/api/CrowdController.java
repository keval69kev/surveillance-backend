package com.example.surveillance_backend.api;

import com.example.surveillance_backend.persistence.CrowdReadRepository;
import com.surveillance.contracts.entity.CrowdCountEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Crowd-count time series for the trend charts.
 */
@RestController
@RequestMapping("/api/crowd")
@CrossOrigin(origins = "*")
public class CrowdController {

    private final CrowdReadRepository crowd;

    public CrowdController(CrowdReadRepository crowd) {
        this.crowd = crowd;
    }

    @GetMapping
    public List<CrowdCountEntity> series(@RequestParam String camera,
                                         @RequestParam(required = false) Long from,
                                         @RequestParam(required = false) Long to) {
        long fromMs = (from != null) ? from : (System.currentTimeMillis() - 3600_000L);
        long toMs = (to != null) ? to : System.currentTimeMillis();
        return crowd.findByCameraIdAndTimestampBetweenOrderByTimestampAsc(camera, fromMs, toMs);
    }
}
