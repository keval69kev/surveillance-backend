package com.example.surveillance_backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Gateway configuration: the camera catalog and the base URLs used to build
 * per-camera media stream URLs and snapshot image URLs for the UI.
 */
@ConfigurationProperties(prefix = "surveillance")
public class SurveillanceProperties {

    private final Media media = new Media();
    private final Snapshot snapshot = new Snapshot();
    private final Reid reid = new Reid();
    private List<Camera> cameras = new ArrayList<>();

    public Media getMedia() { return media; }
    public Snapshot getSnapshot() { return snapshot; }
    public Reid getReid() { return reid; }
    public List<Camera> getCameras() { return cameras; }
    public void setCameras(List<Camera> cameras) { this.cameras = cameras; }

    public static class Media {
        private String hlsBase = "http://localhost:8888";
        private String webrtcBase = "http://localhost:8889";
        /** MediaMTX playback server base, used to extract person clips by time range. */
        private String playbackBase = "http://localhost:9996";

        public String getHlsBase() { return hlsBase; }
        public void setHlsBase(String hlsBase) { this.hlsBase = hlsBase; }
        public String getWebrtcBase() { return webrtcBase; }
        public void setWebrtcBase(String webrtcBase) { this.webrtcBase = webrtcBase; }
        public String getPlaybackBase() { return playbackBase; }
        public void setPlaybackBase(String playbackBase) { this.playbackBase = playbackBase; }
    }

    /** Person Re-ID read config: the Qdrant vector store + the Triton CLIP text encoder. */
    public static class Reid {
        private String qdrantUrl = "http://localhost:6333";
        private String tritonUrl = "http://localhost:8000";
        private String clipTextModel = "clip_text";
        private String clipTextInputName = "text";
        private String clipTextOutputName = "embedding";
        /** Max vector-search results returned by a cloth search. */
        private int searchLimit = 100;
        /** How many recent sightings to scan when building the person list. */
        private int listLimit = 1000;

        public String getQdrantUrl() { return qdrantUrl; }
        public void setQdrantUrl(String qdrantUrl) { this.qdrantUrl = qdrantUrl; }
        public String getTritonUrl() { return tritonUrl; }
        public void setTritonUrl(String tritonUrl) { this.tritonUrl = tritonUrl; }
        public String getClipTextModel() { return clipTextModel; }
        public void setClipTextModel(String clipTextModel) { this.clipTextModel = clipTextModel; }
        public String getClipTextInputName() { return clipTextInputName; }
        public void setClipTextInputName(String clipTextInputName) { this.clipTextInputName = clipTextInputName; }
        public String getClipTextOutputName() { return clipTextOutputName; }
        public void setClipTextOutputName(String clipTextOutputName) { this.clipTextOutputName = clipTextOutputName; }
        public int getSearchLimit() { return searchLimit; }
        public void setSearchLimit(int searchLimit) { this.searchLimit = searchLimit; }
        public int getListLimit() { return listLimit; }
        public void setListLimit(int listLimit) { this.listLimit = listLimit; }
    }

    public static class Snapshot {
        private String baseUrl = "http://localhost:8081/snapshots/";

        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    }

    public static class Camera {
        private String id;
        private String label;
        /** The MediaMTX path this camera publishes to (e.g. "mystream"). */
        private String mediaPath;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public String getMediaPath() { return mediaPath; }
        public void setMediaPath(String mediaPath) { this.mediaPath = mediaPath; }
    }
}
