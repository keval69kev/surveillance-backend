// Admin view: add and manage cameras. Cameras are written to the shared `camera` table;
// streamprocess reconciles its processors against it live (within ~10s), so changes here
// start/stop/retarget cameras without a restart.

const ADMIN_API = `${location.protocol}//${location.host}`;

document.addEventListener("DOMContentLoaded", () => {
    const form = document.getElementById("add-camera-form");
    if (form) form.addEventListener("submit", addCamera);
    // Auto media path: derive from the RTSP URL while the toggle is on.
    const auto = document.getElementById("cam-auto-mediapath");
    const rtsp = document.getElementById("cam-rtsp");
    if (auto) auto.addEventListener("change", applyAutoMediaPath);
    if (rtsp) rtsp.addEventListener("input", () => { if (auto && auto.checked) syncDerivedPath(); });
    applyAutoMediaPath();
});

// last path segment of the RTSP URL, e.g. rtsp://host:8554/cam3 -> "cam3"
function deriveMediaPath(url) {
    if (!url) return "";
    const s = url.split("?")[0].replace(/\/+$/, "");
    const i = s.lastIndexOf("/");
    return i >= 0 ? s.substring(i + 1) : "";
}

function syncDerivedPath() {
    document.getElementById("cam-mediapath").value = deriveMediaPath(val("cam-rtsp"));
}

function applyAutoMediaPath() {
    const on = document.getElementById("cam-auto-mediapath").checked;
    const mp = document.getElementById("cam-mediapath");
    mp.disabled = on;
    mp.classList.toggle("disabled", on);
    if (on) syncDerivedPath();
}

function refreshDashboard() {
    if (typeof loadCameras === "function") loadCameras();
}

async function loadAdminCameras() {
    const tbody = document.getElementById("cameras-tbody");
    tbody.innerHTML = `<tr><td colspan="8" class="hint">Loading…</td></tr>`;
    try {
        const cams = await (await fetch(`${ADMIN_API}/api/admin/cameras`)).json();
        if (!cams.length) {
            tbody.innerHTML = `<tr><td colspan="8" class="hint">No cameras yet — add one on the left.</td></tr>`;
            return;
        }
        tbody.innerHTML = "";
        cams.forEach(c => tbody.appendChild(cameraRow(c)));
    } catch (e) {
        tbody.innerHTML = `<tr><td colspan="8" class="error">Failed to load cameras.</td></tr>`;
    }
}

function cameraRow(c) {
    const tr = document.createElement("tr");
    tr.innerHTML = `
        <td class="mono">${c.id}</td>
        <td>${escapeHtml(c.label || "")}</td>
        <td class="mono rtsp" title="${escapeHtml(c.rtspUrl || "")}">${escapeHtml(truncate(c.rtspUrl, 26))}</td>
        <td>${toggleCell(c.id, "reidEnabled", c.reidEnabled)}</td>
        <td>${toggleCell(c.id, "crowdEnabled", c.crowdEnabled)}</td>
        <td>${toggleCell(c.id, "abandonmentEnabled", c.abandonmentEnabled)}</td>
        <td>${toggleCell(c.id, "enabled", c.enabled)}</td>
        <td><button class="del-btn" title="Delete camera">&times;</button></td>`;
    tr.querySelectorAll(".cam-toggle").forEach(cb =>
        cb.addEventListener("change", () => toggleField(cb.dataset.id, cb.dataset.field, cb.checked)));
    tr.querySelector(".del-btn").addEventListener("click", () => deleteCamera(c.id));
    return tr;
}

function toggleCell(id, field, val) {
    return `<label class="switch"><input type="checkbox" class="cam-toggle" data-id="${id}" data-field="${field}" ${val ? "checked" : ""}/><span class="slider"></span></label>`;
}

async function addCamera(e) {
    e.preventDefault();
    const msg = document.getElementById("add-camera-msg");
    const mediaPath = chk("cam-auto-mediapath") ? deriveMediaPath(val("cam-rtsp")) : val("cam-mediapath");
    const body = {
        id: val("cam-id"),
        label: val("cam-label"),
        rtspUrl: val("cam-rtsp"),
        mediaPath: mediaPath,
        reidEnabled: chk("cam-reid"),
        crowdEnabled: chk("cam-crowd"),
        abandonmentEnabled: chk("cam-abandon"),
        enabled: chk("cam-enabled"),
    };
    if (!body.rtspUrl) {
        setMsg(msg, "RTSP URL is required.", false);
        return;
    }
    try {
        const res = await fetch(`${ADMIN_API}/api/admin/cameras`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body),
        });
        if (!res.ok) {
            setMsg(msg, `Failed (${res.status}): ${await res.text()}`, false);
            return;
        }
        const cam = await res.json();
        setMsg(msg, `Added "${cam.id}". streamprocess will start it within ~10s.`, true);
        resetForm();
        loadAdminCameras();
        refreshDashboard();
    } catch (err) {
        setMsg(msg, "Failed: " + err, false);
    }
}

async function toggleField(id, field, checked) {
    try {
        await fetch(`${ADMIN_API}/api/admin/cameras/${id}`, {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ [field]: checked }),
        });
    } catch (e) {
        loadAdminCameras(); // revert UI to server state on failure
    }
}

async function deleteCamera(id) {
    if (!confirm(`Delete camera "${id}"? streamprocess will stop processing it.`)) return;
    try {
        await fetch(`${ADMIN_API}/api/admin/cameras/${id}`, { method: "DELETE" });
        loadAdminCameras();
        refreshDashboard();
    } catch (e) { /* ignore */ }
}

// ---- helpers ----
function val(id) { return document.getElementById(id).value.trim(); }
function chk(id) { return document.getElementById(id).checked; }
function truncate(s, n) { s = s || ""; return s.length > n ? s.slice(0, n) + "…" : s; }
function setMsg(el, text, ok) { el.textContent = text; el.className = "form-msg " + (ok ? "ok" : "error"); }
function resetForm() {
    document.getElementById("add-camera-form").reset();
    ["cam-crowd", "cam-abandon", "cam-enabled"].forEach(i => document.getElementById(i).checked = true);
    applyAutoMediaPath();
}
function escapeHtml(s) {
    return (s || "").replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}
