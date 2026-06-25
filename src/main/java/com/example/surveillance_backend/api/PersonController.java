package com.example.surveillance_backend.api;

import com.example.surveillance_backend.api.dto.PersonDto;
import com.example.surveillance_backend.api.dto.PersonSightingDto;
import com.example.surveillance_backend.config.SurveillanceProperties;
import com.example.surveillance_backend.persistence.CameraRepository;
import com.example.surveillance_backend.service.ClipTextEncoder;
import com.example.surveillance_backend.service.QdrantPersonService;
import com.surveillance.contracts.entity.CameraEntity;
import com.surveillance.contracts.model.PersonSighting;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cross-camera person Re-ID read API, backed by Qdrant.
 *
 *   GET /api/persons                 — recent persons (grouped by personId)
 *   GET /api/persons/{id}/sightings  — one person's cross-camera timeline (snapshot + clip URLs)
 *   GET /api/persons/search          — cloth-description search (free text ?q= and/or ?attr=)
 */
@RestController
@RequestMapping("/api/persons")
@CrossOrigin(origins = "*")
public class PersonController {

    private final QdrantPersonService persons;
    private final ClipTextEncoder textEncoder;
    private final SurveillanceProperties props;
    private final CameraRepository cameras;

    public PersonController(QdrantPersonService persons, ClipTextEncoder textEncoder,
                            SurveillanceProperties props, CameraRepository cameras) {
        this.persons = persons;
        this.textEncoder = textEncoder;
        this.props = props;
        this.cameras = cameras;
    }

    @GetMapping
    public List<PersonDto> list(@RequestParam(required = false) Long from,
                                @RequestParam(required = false) Long to,
                                @RequestParam(required = false) String camera) {
        String snapBase = props.getSnapshot().getBaseUrl();
        return persons.listPersons(from, to, camera).stream()
                .map(p -> new PersonDto(p.personId(), p.firstSeen(), p.lastSeen(),
                        p.sightingCount(), resolveUrl(snapBase, p.thumbnailKey())))
                .toList();
    }

    @GetMapping("/{id}/sightings")
    public List<PersonSightingDto> sightings(@PathVariable String id) {
        return persons.sightingsFor(id).stream().map(this::toDto).toList();
    }

    @GetMapping("/search")
    public List<PersonSightingDto> search(@RequestParam(required = false) String q,
                                          @RequestParam(required = false) String camera,
                                          @RequestParam(required = false) List<String> attr) {
        // Attributes are stored as label -> "true", so an attribute filter is a presence match.
        Map<String, String> attrs = new LinkedHashMap<>();
        if (attr != null) {
            attr.forEach(a -> attrs.put(a, "true"));
        }
        float[] clothVector = (q != null && !q.isBlank()) ? textEncoder.encode(q) : null;
        int limit = props.getReid().getSearchLimit();
        return persons.search(clothVector, camera, attrs, limit).stream().map(this::toDto).toList();
    }

    // ---- mapping ----

    private PersonSightingDto toDto(PersonSighting s) {
        String snapUrl = resolveUrl(props.getSnapshot().getBaseUrl(), s.getSnapshotKey());
        return new PersonSightingDto(s.getId(), s.getPersonId(), s.getCameraId(),
                s.getStartTime(), s.getEndTime(), snapUrl, buildClipUrl(s), s.getScore(), s.getAttributes());
    }

    /** MediaMTX playback URL extracting the [start, end] window of the sighting's recording. */
    private String buildClipUrl(PersonSighting s) {
        String mediaPath = (s.getMediaPath() != null && !s.getMediaPath().isBlank())
                ? s.getMediaPath() : resolveMediaPath(s.getCameraId());
        if (mediaPath == null) {
            return null;
        }
        String startIso = Instant.ofEpochMilli(s.getStartTime()).toString();
        double duration = Math.max(1.0, (s.getEndTime() - s.getStartTime()) / 1000.0 + 1.0);
        String base = stripTrailingSlash(props.getMedia().getPlaybackBase());
        return base + "/get?path=" + enc(mediaPath)
                + "&start=" + enc(startIso)
                + "&duration=" + duration
                + "&format=mp4";
    }

    private String resolveMediaPath(String cameraId) {
        return cameras.findById(cameraId)
                .map(CameraEntity::getMediaPath)
                .filter(p -> p != null && !p.isBlank())
                .orElse(null);
    }

    private static String resolveUrl(String base, String key) {
        return (key == null || key.isBlank()) ? null : base + key;
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static String stripTrailingSlash(String s) {
        return (s != null && s.endsWith("/")) ? s.substring(0, s.length() - 1) : s;
    }
}
