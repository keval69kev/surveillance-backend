package com.example.surveillance_backend.service;

import com.example.surveillance_backend.config.SurveillanceProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Encodes a free-text clothing description into the CLIP text space so it can be searched
 * against stored {@code cloth} image embeddings. Calls a Triton {@code clip_text} model over
 * the HTTP/REST (KServe v2) API.
 *
 * The model is expected to accept a raw string (BYTES input) and return the text embedding —
 * i.e. a Triton Python-backend / ensemble that tokenizes (CLIP BPE) and runs the text encoder
 * internally — so the gateway needs no tokenizer.
 */
@Service
public class ClipTextEncoder {

    private static final Logger log = LoggerFactory.getLogger(ClipTextEncoder.class);

    private final RestClient http;
    private final String model;
    private final String inputName;
    private final String outputName;

    public ClipTextEncoder(SurveillanceProperties props) {
        this.http = RestClient.builder().baseUrl(props.getReid().getTritonUrl()).build();
        this.model = props.getReid().getClipTextModel();
        this.inputName = props.getReid().getClipTextInputName();
        this.outputName = props.getReid().getClipTextOutputName();
    }

    /** @return L2-normalized text embedding, or {@code null} if encoding failed. */
    @SuppressWarnings("unchecked")
    public float[] encode(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            Map<String, Object> input = Map.of(
                    "name", inputName,
                    "shape", List.of(1),
                    "datatype", "BYTES",
                    "data", List.of(text));
            Map<String, Object> body = Map.of("inputs", List.of(input));

            Map<?, ?> resp = http.post().uri("/v2/models/{m}/infer", model)
                    .body(body).retrieve().body(Map.class);
            if (resp == null) {
                return null;
            }
            Object outputsObj = resp.get("outputs");
            if (!(outputsObj instanceof List<?> outputs) || outputs.isEmpty()) {
                return null;
            }
            Map<String, Object> chosen = null;
            for (Object o : outputs) {
                if (o instanceof Map<?, ?> om && outputName.equals(om.get("name"))) {
                    chosen = (Map<String, Object>) om;
                    break;
                }
            }
            if (chosen == null && outputs.get(0) instanceof Map<?, ?> first) {
                chosen = (Map<String, Object>) first;
            }
            if (chosen == null || !(chosen.get("data") instanceof List<?> data)) {
                return null;
            }
            float[] vec = new float[data.size()];
            for (int i = 0; i < data.size(); i++) {
                vec[i] = (data.get(i) instanceof Number n) ? n.floatValue() : 0f;
            }
            return l2normalize(vec);
        } catch (Exception e) {
            log.error("CLIP text encode failed (model={}): {}", model, e.getMessage());
            return null;
        }
    }

    private static float[] l2normalize(float[] v) {
        double sum = 0;
        for (float x : v) {
            sum += (double) x * x;
        }
        float norm = (float) Math.sqrt(sum);
        if (norm > 1e-12f) {
            for (int i = 0; i < v.length; i++) {
                v[i] /= norm;
            }
        }
        return v;
    }
}
