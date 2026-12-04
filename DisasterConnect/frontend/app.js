const $ = s => document.querySelector(s);
const ses = () => JSON.parse(localStorage.getItem("dc_user") || "null");
const esc = s => String(s ?? "").replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`);
const say = t => $("#msg").textContent = t;

// ---- Offline outbox (IndexedDB): requests wait here until they reach the server
const db = new Promise((ok, no) => { const r = indexedDB.open("dc", 1);
  r.onupgradeneeded = () => r.result.createObjectStore("outbox", { keyPath: "clientId" });
  r.onsuccess = () => ok(r.result); r.onerror = no; });
const store = async (mode, fn) => { const d = await db;
  return new Promise((ok, no) => { const t = d.transaction("outbox", mode), q = fn(t.objectStore("outbox"));
    t.oncomplete = () => ok(q && q.result); t.onerror = no; }); };
const queued = () => store("readonly", s => s.getAll());
const count = async () => $("#qCount").textContent = (await queued()).length;

async function api(path, opt = {}) {
  const u = ses();
  const r = await fetch(API + path, { ...opt, body: opt.body && JSON.stringify(opt.body),
    headers: { "Content-Type": "application/json", ...(u && { Authorization: u.token }) } });
  if (!r.ok) throw Object.assign(new Error(await r.text()), { status: r.status });
  return r.json();
}

// ---- Submit a request: send now if online, otherwise keep it on the device
$("#reqForm").onsubmit = async e => {
  e.preventDefault();
  const rec = { clientId: crypto.randomUUID(), ...Object.fromEntries(new FormData(e.target)) };
  try {
    if (!navigator.onLine) throw new Error("offline");
    await api("/requests", { method: "POST", body: rec });
    say("Request sent. Help team will review it.");
  } catch (err) {
    if (err.status) return say("Request not accepted. Check the form and try again.");
    await store("readwrite", s => s.put(rec));
    say("No connection. Saved on this device. It will send automatically when internet returns.");
  }
  e.target.reset(); count();
};

// ---- Sync pending records (the server ignores duplicates using clientId)
async function sync() {
  if (!navigator.onLine || sync.busy) return;
  sync.busy = true; let sent = 0;
  for (const rec of await queued()) {
    try { await api("/requests", { method: "POST", body: rec }); await store("readwrite", s => s.delete(rec.clientId)); sent++; }
    catch (e) { if (!e.status) break; }
  }
  sync.busy = false; count(); if (sent && ses()) load();
}
setInterval(sync, 15000); // keeps retrying every 15 seconds, even if the internet never dropped but the server was down
$("#syncBtn").onclick = sync;

// ---- Staff login and views
function render() {
  const u = ses(), staff = u && u.role !== "VOLUNTEER";
  $("#authBtn").textContent = u ? `Log out (${u.name})` : "Staff login";
  $("#formView").hidden = staff; $("#dashView").hidden = !staff;
  $("#formTitle").textContent = u && u.role === "VOLUNTEER" ? "Volunteer entry" : "Request assistance";
  $("#dashTitle").textContent = u && u.role === "NGO" ? "Assigned requests" : "All requests";
  $("#clearBtn").hidden = !(u && u.role === "ADMIN");
  if (staff) load();
}
$("#authBtn").onclick = () => {
  if (ses()) { localStorage.removeItem("dc_user"); render(); } else $("#loginView").hidden = !$("#loginView").hidden;
};
$("#loginForm").onsubmit = async e => {
  e.preventDefault();
  try {
    localStorage.setItem("dc_user", JSON.stringify(await api("/login", { method: "POST", body: Object.fromEntries(new FormData(e.target)) })));
    $("#loginView").hidden = true; e.target.reset(); $("#loginMsg").textContent = ""; render();
  } catch { $("#loginMsg").textContent = "Login failed. Check username, password and internet."; }
};

// ---- Dashboard (Admin and NGO)
const opts = (list, cur) => list.map(v => `<option ${v === cur ? "selected" : ""}>${v}</option>`).join("");
function actions(r, people, u) {
  const del = u.role === "ADMIN" ? ` <button class="ghost" onclick="del(${r.id})">Delete</button>` : "";
  if (r.status === "RESOLVED") return "<b>RESOLVED</b>" + del;
  if (u.role === "NGO") return `<b>${r.status}</b> <button onclick="save(${r.id},{status:'RESOLVED'})">Mark resolved</button>`;
  return `<b>${r.status}</b><br><select id="p${r.id}">${opts(["LOW", "MEDIUM", "HIGH", "CRITICAL"], r.priority)}</select>
    <select id="a${r.id}"><option value="">Assign to</option>${people.map(p => `<option value="${esc(p.username)}" ${p.username === r.assignedTo ? "selected" : ""}>${esc(p.name)}</option>`).join("")}</select>
    <button onclick="adminSave(${r.id})">Save</button>` + del;
}
const save = async (id, body) => { await api("/requests/" + id, { method: "PUT", body }); load(); };
const adminSave = id => { const a = $("#a" + id).value; save(id, { priority: $("#p" + id).value, assignedTo: a, status: a ? "ASSIGNED" : "VERIFIED" }); };
const del = async id => { if (confirm("Delete this request permanently?")) { await api("/requests/" + id, { method: "DELETE" }); load(); } };
$("#clearBtn").onclick = async () => { if (confirm("Delete ALL resolved requests?")) { await api("/requests/resolved", { method: "DELETE" }); load(); } };
async function load() {
  const u = ses();
  try {
    const rows = await api("/requests"), people = u.role === "ADMIN" ? await api("/assignees") : [];
    $("#rows").innerHTML = rows.map(r => `<tr><td><b>${esc(r.type)}</b><br><small>${esc(r.source)}</small></td>
      <td>${esc(r.name)}<br><small>${esc(r.phone)} | ${esc(r.location)}</small><br><small>${esc(r.details)}</small></td>
      <td>${actions(r, people, u)}</td></tr>`).join("") || "<tr><td>No requests yet.</td></tr>";
  } catch (e) { if (e.status === 401) { localStorage.removeItem("dc_user"); render(); } }
}

// ---- Start
const net = () => { $("#net").textContent = navigator.onLine ? "Online" : "Offline"; $("#net").classList.toggle("off", !navigator.onLine); };
addEventListener("online", () => { net(); sync(); }); addEventListener("offline", net);
net(); count(); render(); sync();
if ("serviceWorker" in navigator) navigator.serviceWorker.register("sw.js");
