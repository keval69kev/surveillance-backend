package com.example.surveillance_backend.service;

import com.example.surveillance_backend.config.SurveillanceProperties;
import com.surveillance.contracts.model.PersonSighting;
import com.surveillance.contracts.model.SightingFields;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Read access to the Qdrant {@code person_sightings} collection (REST API). Person-level
 * views are derived by grouping sightings on {@code personId} — there is no separate person
 * table. Supports the timeline view, the person list, and cloth/attribute search.
 *
 * Responses are deserialized into plain Maps/Lists to stay independent of the Jackson
 * version on the classpath.
 */
@Service
public class QdrantPersonService {

    private final RestClient http;
    private final int listLimit;

    public QdrantPersonService(SurveillanceProperties props) {
        this.http = RestClient.builder().baseUrl(props.getReid().getQdrantUrl()).build();
        this.listLimit = props.getReid().getListLimit();
    }

    /** All sightings of one person, oldest first (for the cross-camera timeline). */
    public List<PersonSighting> sightingsFor(String personId) {
        return scroll(filter(null, null, null, null, personId), 512, true);
    }

    /** Recent persons, grouped from the latest sightings. Optional camera / time filters. */
    public List<PersonSummary> listPersons(Long from, Long to, String camera) {
        List<PersonSighting> recent = scroll(filter(camera, from, to, null, null), listLimit, false);
        Map<String, Agg> byPerson = new LinkedHashMap<>();
        for (PersonSighting s : recent) {
            if (s.getPersonId() == null) {
                continue;
            }
            Agg a = byPerson.get(s.getPersonId());
            if (a == null) {
                a = new Agg();
                a.first = s.getStartTime();
                a.last = s.getEndTime();
                a.thumb = s.getSnapshotKey(); // newest first => representative thumbnail
                byPerson.put(s.getPersonId(), a);
            } else {
                a.first = Math.min(a.first, s.getStartTime());
                a.last = Math.max(a.last, s.getEndTime());
            }
            a.count++;
        }
        List<PersonSummary> out = new ArrayList<>();
        byPerson.forEach((id, a) -> out.add(new PersonSummary(id, a.first, a.last, a.count, a.thumb)));
        out.sort(Comparator.comparingLong(PersonSummary::lastSeen).reversed());
        return out;
    }

    /**
     * Cloth-description search. With a query vector, runs a {@code cloth} vector search;
     * without one (attribute-only), scrolls the attribute filter. Both honor optional
     * camera + attribute filters.
     */
    public List<PersonSighting> search(float[] clothVector, String camera, Map<String, String> attrs, int limit) {
        Map<String, Object> filter = filter(camera, null, null, attrs, null);
        if (clothVector == null) {
            return scroll(filter, limit, false);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("query", clothVector);
        body.put("using", SightingFields.VECTOR_CLOTH);
        if (filter != null) {
            body.put("filter", filter);
        }
        body.put("limit", limit);
        body.put("with_payload", true);
        Map<?, ?> resp = http.post().uri("/collections/{c}/points/query", SightingFields.COLLECTION)
                .body(body).retrieve().body(Map.class);
        return extractPoints(resp);
    }

    // ---- internals ----

    private List<PersonSighting> scroll(Map<String, Object> filter, int limit, boolean ascending) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (filter != null) {
            body.put("filter", filter);
        }
        body.put("limit", limit);
        body.put("with_payload", true);
        body.put("with_vector", false);
        body.put("order_by", Map.of("key", SightingFields.START_TIME,
                "direction", ascending ? "asc" : "desc"));
        Map<?, ?> resp = http.post().uri("/collections/{c}/points/scroll", SightingFields.COLLECTION)
                .body(body).retrieve().body(Map.class);
        return extractPoints(resp);
    }

    @SuppressWarnings("unchecked")
    private List<PersonSighting> extractPoints(Map<?, ?> resp) {
        List<PersonSighting> out = new ArrayList<>();
        if (resp == null) {
            return out;
        }
        Object result = resp.get("result");
        if (!(result instanceof Map<?, ?> resultMap)) {
            return out;
        }
        Object points = resultMap.get("points");
        if (points instanceof List<?> list) {
            for (Object p : list) {
                if (p instanceof Map<?, ?> pm) {
                    out.add(mapPoint((Map<String, Object>) pm));
                }
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private PersonSighting mapPoint(Map<String, Object> p) {
        PersonSighting s = new PersonSighting();
        s.setId(str(p.get("id")));
        s.setScore(asFloat(p.get("score")));
        Object payload = p.get("payload");
        if (payload instanceof Map<?, ?> plRaw) {
            Map<String, Object> pl = (Map<String, Object>) plRaw;
            s.setPersonId(str(pl.get(SightingFields.PERSON_ID)));
            s.setCameraId(str(pl.get(SightingFields.CAMERA_ID)));
            s.setMediaPath(str(pl.get(SightingFields.MEDIA_PATH)));
            s.setStartTime(asLong(pl.get(SightingFields.START_TIME)));
            s.setEndTime(asLong(pl.get(SightingFields.END_TIME)));
            s.setSnapshotKey(str(pl.get(SightingFields.SNAPSHOT_KEY)));
            Object attrs = pl.get("attributes");
            if (attrs instanceof Map<?, ?> am) {
                Map<String, String> m = new LinkedHashMap<>();
                am.forEach((k, v) -> m.put(String.valueOf(k), str(v)));
                s.setAttributes(m);
            }
        }
        return s;
    }

    /** Builds a Qdrant {@code must} filter from optional constraints (null parts skipped). */
    private Map<String, Object> filter(String camera, Long from, Long to,
                                       Map<String, String> attrs, String personId) {
        List<Object> must = new ArrayList<>();
        if (personId != null) {
            must.add(Map.of("key", SightingFields.PERSON_ID, "match", Map.of("value", personId)));
        }
        if (camera != null && !camera.isBlank()) {
            must.add(Map.of("key", SightingFields.CAMERA_ID, "match", Map.of("value", camera)));
        }
        if (from != null || to != null) {
            Map<String, Object> range = new LinkedHashMap<>();
            if (from != null) {
                range.put("gte", from);
            }
            if (to != null) {
                range.put("lte", to);
            }
            must.add(Map.of("key", SightingFields.START_TIME, "range", range));
        }
        if (attrs != null) {
            attrs.forEach((k, v) -> must.add(
                    Map.of("key", "attributes." + k, "match", Map.of("value", v))));
        }
        return must.isEmpty() ? null : Map.of("must", must);
    }

    private static String str(Object o) {
        return (o == null) ? null : String.valueOf(o);
    }

    private static long asLong(Object o) {
        return (o instanceof Number n) ? n.longValue() : 0L;
    }

    private static float asFloat(Object o) {
        return (o instanceof Number n) ? n.floatValue() : 0f;
    }

    /** A person aggregated from their sightings. */
    public record PersonSummary(String personId, long firstSeen, long lastSeen, int sightingCount,
                                String thumbnailKey) {
    }

    private static final class Agg {
        long first;
        long last;
        int count;
        String thumb;
    }
}
