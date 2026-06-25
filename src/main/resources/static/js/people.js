// People view: cross-camera person Re-ID. Browse recent people or search by clothing
// description, then open a person to see their appearances across cameras and play the
// recorded clip for each sighting.

const PEOPLE_API = `${location.protocol}//${location.host}`;

document.addEventListener("DOMContentLoaded", () => {
    setupMainNav();
    populateCameraFilter();
    document.getElementById("cloth-search-btn").addEventListener("click", runClothSearch);
    document.getElementById("people-refresh").addEventListener("click", loadPeople);
    document.getElementById("cloth-q").addEventListener("keydown", (e) => {
        if (e.key === "Enter") runClothSearch();
    });
});

// ---- Top-level Dashboard / People / Admin navigation ----
function setupMainNav() {
    const views = {
        dashboard: document.querySelector("main.dashboard"),
        people: document.getElementById("people-view"),
        admin: document.getElementById("admin-view"),
    };
    document.querySelectorAll(".main-nav button").forEach(btn => {
        btn.addEventListener("click", () => {
            const view = btn.dataset.view;
            Object.entries(views).forEach(([k, el]) => { if (el) el.hidden = (k !== view); });
            document.body.classList.toggle("view-people", view === "people");
            document.body.classList.toggle("view-admin", view === "admin");
            document.querySelectorAll(".main-nav button").forEach(b => b.classList.remove("active"));
            btn.classList.add("active");
            if (view === "people" && !document.getElementById("people-list").dataset.loaded) {
                loadPeople();
            }
            if (view === "admin" && typeof loadAdminCameras === "function") {
                loadAdminCameras();
            }
        });
    });
}

async function populateCameraFilter() {
    try {
        const cams = await (await fetch(`${PEOPLE_API}/api/cameras`)).json();
        const sel = document.getElementById("cloth-camera");
        cams.forEach(c => {
            const opt = document.createElement("option");
            opt.value = c.id;
            opt.textContent = c.label || c.id;
            sel.appendChild(opt);
        });
    } catch (e) { /* camera filter is optional */ }
}

// ---- People list ----
async function loadPeople() {
    const list = document.getElementById("people-list");
    list.innerHTML = `<p class="hint">Loading people…</p>`;
    try {
        const people = await (await fetch(`${PEOPLE_API}/api/persons`)).json();
        renderPeople(people.map(p => ({
            personId: p.personId,
            thumbnailUrl: p.thumbnailUrl,
            line1: `${p.sightingCount} sighting${p.sightingCount === 1 ? "" : "s"}`,
            line2: `last seen ${new Date(p.lastSeen).toLocaleString()}`,
        })));
        list.dataset.loaded = "1";
    } catch (e) {
        list.innerHTML = `<p class="error">Failed to load people.</p>`;
    }
}

// ---- Cloth-description search ----
async function runClothSearch() {
    const q = document.getElementById("cloth-q").value.trim();
    const attrsRaw = document.getElementById("cloth-attrs").value.trim();
    const camera = document.getElementById("cloth-camera").value;
    const params = new URLSearchParams();
    if (q) params.set("q", q);
    if (camera) params.set("camera", camera);
    attrsRaw.split(",").map(s => s.trim()).filter(Boolean).forEach(a => params.append("attr", a));

    const list = document.getElementById("people-list");
    list.innerHTML = `<p class="hint">Searching…</p>`;
    try {
        const sightings = await (await fetch(`${PEOPLE_API}/api/persons/search?${params}`)).json();
        // Group sightings into unique people, best (first) match per person.
        const seen = new Map();
        sightings.forEach(s => {
            if (!seen.has(s.personId)) {
                seen.set(s.personId, {
                    personId: s.personId,
                    thumbnailUrl: s.snapshotUrl,
                    line1: `on ${s.cameraId}`,
                    line2: s.score ? `match ${(s.score * 100).toFixed(0)}%` : new Date(s.startTime).toLocaleString(),
                });
            }
        });
        if (seen.size === 0) {
            list.innerHTML = `<p class="hint">No matches.</p>`;
            return;
        }
        renderPeople([...seen.values()]);
    } catch (e) {
        list.innerHTML = `<p class="error">Search failed.</p>`;
    }
}

function renderPeople(items) {
    const list = document.getElementById("people-list");
    list.innerHTML = "";
    items.forEach(it => {
        const card = document.createElement("div");
        card.className = "person-card";
        card.innerHTML = `
            ${it.thumbnailUrl
                ? `<img src="${it.thumbnailUrl}" alt="person" />`
                : `<div class="person-thumb-empty">no image</div>`}
            <div class="person-meta">
                <span class="person-id" title="${it.personId}">${shortId(it.personId)}</span>
                <span class="person-sub">${it.line1}</span>
                <span class="person-sub">${it.line2}</span>
            </div>`;
        card.addEventListener("click", () => openPerson(it.personId));
        list.appendChild(card);
    });
}

// ---- Person detail: cross-camera timeline with clips ----
async function openPerson(personId) {
    const detail = document.getElementById("person-detail");
    detail.querySelector("h2").textContent = `Person ${shortId(personId)}`;
    const timeline = document.getElementById("sightings-timeline");
    timeline.innerHTML = `<p class="hint">Loading appearances…</p>`;
    try {
        const sightings = await (await fetch(`${PEOPLE_API}/api/persons/${personId}/sightings`)).json();
        if (!sightings.length) {
            timeline.innerHTML = `<p class="hint">No appearances recorded.</p>`;
            return;
        }
        timeline.innerHTML = "";
        sightings.forEach(s => timeline.appendChild(sightingRow(s)));
    } catch (e) {
        timeline.innerHTML = `<p class="error">Failed to load appearances.</p>`;
    }
}

function sightingRow(s) {
    const row = document.createElement("div");
    row.className = "sighting-row";
    const attrs = s.attributes ? Object.keys(s.attributes) : [];
    row.innerHTML = `
        <div class="sighting-head">
            <span class="badge cam">${s.cameraId}</span>
            <span class="sighting-time">${new Date(s.startTime).toLocaleString()}
                — ${new Date(s.endTime).toLocaleTimeString()}</span>
        </div>
        <div class="sighting-media">
            ${s.snapshotUrl ? `<img class="sighting-thumb" src="${s.snapshotUrl}" alt="snapshot" />` : ""}
            ${s.clipUrl
                ? `<video class="sighting-clip" controls preload="none" poster="${s.snapshotUrl || ""}" src="${s.clipUrl}"></video>`
                : `<div class="no-clip">No recording available</div>`}
        </div>
        ${attrs.length ? `<div class="sighting-attrs">${attrs.map(a => `<span class="attr-chip">${a}</span>`).join("")}</div>` : ""}`;
    return row;
}

function shortId(id) {
    return id ? id.slice(0, 8) : "—";
}
