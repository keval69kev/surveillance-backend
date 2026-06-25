package com.example.surveillance_backend.api;

import com.example.surveillance_backend.api.dto.CameraDto;
import com.example.surveillance_backend.config.SurveillanceProperties;
import com.example.surveillance_backend.persistence.CameraRepository;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes the camera catalog (from the shared {@code camera} table, managed via the Admin UI)
 * with browser-playable stream URLs (HLS + WebRTC) built from the configured MediaMTX base URLs.
 * Cameras without a media path (e.g. direct external RTSP) get null stream URLs — they are still
 * processed by streamprocess, just not previewable in the browser.
 */
@RestController
@RequestMapping("/api/cameras")
@CrossOrigin(origins = "*")
public class CameraController {

    private final CameraRepository cameras;
    private final SurveillanceProperties props;

    public CameraController(CameraRepository cameras, SurveillanceProperties props) {
        this.cameras = cameras;
        this.props = props;
    }

    @GetMapping
    public List<CameraDto> cameras() {
        String hlsBase = stripTrailingSlash(props.getMedia().getHlsBase());
        String webrtcBase = stripTrailingSlash(props.getMedia().getWebrtcBase());
        return cameras.findAllByOrderByCreatedAtAsc().stream()
                .map(c -> {
                    boolean hasPath = c.getMediaPath() != null && !c.getMediaPath().isBlank();
                    String hls = hasPath ? hlsBase + "/" + c.getMediaPath() + "/index.m3u8" : null;
                    String webrtc = hasPath ? webrtcBase + "/" + c.getMediaPath() : null;
                    return new CameraDto(c.getId(), c.getLabel(), hls, webrtc);
                })
                .toList();
    }

    private String stripTrailingSlash(String s) {
        return (s != null && s.endsWith("/")) ? s.substring(0, s.length() - 1) : s;
    }
}
