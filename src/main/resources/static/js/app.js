// Surveillance dashboard.
// Video comes from the media server (HLS) directly — never through Java.
// JSON data (crowd counts, alerts) comes over WebSocket + REST from the gateway.

const API_BASE = `${location.protocol}//${location.host}`;
const WS_BASE = `${location.protocol === "https:" ? "wss" : "ws"}://${location.host}`;

document.addEventListener("DOMContentLoaded", async () => {
    setupViewToggle();
    setupModal();
    await loadCameras();
    await loadAlertHistory();
    connectCrowd();
    connectAlerts();
});

// ---- View mode toggle (live only vs live + crowd count) ----
function setupViewToggle() {
    document.querySelectorAll(".view-toggle button").forEach(btn => {
        btn.addEventListener("click", () => {
            const mode = btn.dataset.mode;
            document.body.classList.toggle("mode-crowd", mode === "crowd");
            document.body.classList.toggle("mode-live", mode === "live");
            document.querySelectorAll(".view-toggle button").forEach(b => b.classList.remove("active"));
            btn.classList.add("active");
        });
    });
}

// ---- Cameras ----
async function loadCameras() {
    const grid = document.getElementById("camera-grid");
    let cameras = [];
    try {
        const res = await fetch(`${API_BASE}/api/cameras`);
        cameras = await res.json();
    } catch (e) {
        grid.innerHTML = `<div class="error">Failed to load cameras: ${e}</div>`;
        return;
    }
    if (!cameras.length) {
        grid.innerHTML = `<div class="error">No cameras configured.</div>`;
        return;
    }
    grid.innerHTML = "";
    cameras.forEach(cam => grid.appendChild(buildCameraTile(cam)));
}

function buildCameraTile(cam) {
    const tile = document.createElement("div");
    tile.className = "camera-card";
    tile.dataset.cameraId = cam.id;
    // Embed MediaMTX's own player page (same-origin to the media server) so its
    // session-cookie / hls.js handling works without cross-origin issues.
    const playerUrl = playerUrlFor(cam);
    tile.innerHTML = `
        <div class="card-header">
            <h2>${cam.label || cam.id}</h2>
            <span class="cam-id">${cam.id}</span>
        </div>
        <div class="video-container">
            ${playerUrl
                ? `<iframe class="cam-frame" src="${playerUrl}" allow="autoplay; fullscreen" allowfullscreen></iframe>`
                : `<div class="placeholder"><p>No stream URL</p></div>`}
        </div>
        <div class="crowd-bar">
            <span class="crowd-label">Crowd count</span>
            <span class="crowd-value" id="crowd-${cam.id}">—</span>
        </div>`;
    return tile;
}

// Derive the MediaMTX player page URL (e.g. http://host:8888/mystream/) from the HLS url.
function playerUrlFor(cam) {
    if (!cam.hlsUrl) return null;
    return cam.hlsUrl.replace(/index\.m3u8.*$/, "");
}

// ---- Crowd counts (WS) ----
function connectCrowd() {
    const ws = new WebSocket(`${WS_BASE}/ws/crowd`);
    ws.onmessage = (event) => {
        const d = JSON.parse(event.data);
        const el = document.getElementById(`crowd-${d.cameraId}`);
        if (el) el.textContent = d.count;
    };
    ws.onclose = () => setTimeout(connectCrowd, 3000);
}

// ---- Alerts (WS + REST history) ----
function connectAlerts() {
    const ws = new WebSocket(`${WS_BASE}/ws/alerts`);
    ws.onopen = () => setConnected(true);
    ws.onclose = () => { setConnected(false); setTimeout(connectAlerts, 3000); };
    ws.onmessage = (event) => {
        const d = JSON.parse(event.data);
        prependAlert(d.alertId, d.cameraId, d.className, d.timestamp || Date.now());
    };
}

async function loadAlertHistory() {
    try {
        const res = await fetch(`${API_BASE}/api/alerts`);
        const alerts = await res.json();
        const ul = document.getElementById("alerts-list");
        ul.innerHTML = alerts.length ? "" : `<li class="info">No alerts yet.</li>`;
        alerts.forEach(a => appendAlert(a.id, a.cameraId, a.className, a.alertTime));
    } catch (e) {
        document.getElementById("alerts-list").innerHTML = `<li class="error">Failed to load alerts.</li>`;
    }
}

function alertItem(id, cameraId, className, ts) {
    const li = document.createElement("li");
    li.className = "alert-item";
    li.innerHTML = `<span class="badge">${className}</span>
        <span class="alert-text">abandoned on <b>${cameraId}</b></span>
        <span class="alert-time">${new Date(ts).toLocaleTimeString()}</span>`;
    if (id) li.addEventListener("click", () => openAlert(id));
    return li;
}

function prependAlert(id, cameraId, className, ts) {
    const ul = document.getElementById("alerts-list");
    if (ul.querySelector(".info")) ul.innerHTML = "";
    ul.prepend(alertItem(id, cameraId, className, ts));
    while (ul.children.length > 100) ul.removeChild(ul.lastChild);
}

function appendAlert(id, cameraId, className, ts) {
    document.getElementById("alerts-list").appendChild(alertItem(id, cameraId, className, ts));
}

// ---- Alert detail modal (with object image) ----
function setupModal() {
    document.getElementById("modal-close").addEventListener("click", closeAlert);
    document.getElementById("alert-modal").addEventListener("click", (e) => {
        if (e.target.id === "alert-modal") closeAlert();
    });
}

async function openAlert(id) {
    try {
        const res = await fetch(`${API_BASE}/api/alerts/${id}`);
        if (!res.ok) return;
        const a = await res.json();
        document.getElementById("modal-title").textContent = `Abandoned ${a.className}`;
        const img = document.getElementById("modal-image");
        if (a.snapshotUrl) { img.src = a.snapshotUrl; img.style.display = "block"; }
        else { img.style.display = "none"; }
        document.getElementById("modal-meta").innerHTML = `
            <dt>Camera</dt><dd>${a.cameraId}</dd>
            <dt>Object</dt><dd>${a.className}</dd>
            <dt>First seen</dt><dd>${new Date(a.firstSeen).toLocaleString()}</dd>
            <dt>Alerted</dt><dd>${new Date(a.alertTime).toLocaleString()}</dd>
            <dt>Status</dt><dd>${a.status}</dd>`;
        document.getElementById("alert-modal").hidden = false;
    } catch (e) { console.warn("Failed to open alert", e); }
}

function closeAlert() {
    document.getElementById("alert-modal").hidden = true;
}

function setConnected(ok) {
    const dot = document.getElementById("ws-status");
    dot.classList.toggle("connected", ok);
    dot.classList.toggle("disconnected", !ok);
    document.getElementById("ws-status-text").textContent = ok ? "Connected" : "Disconnected";
}
