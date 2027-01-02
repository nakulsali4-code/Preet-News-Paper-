(() => {
  "use strict";

  const SYNC_URL =
    "https://script.google.com/macros/s/AKfycbx55gGNIvr4xBPpk4d2QvEqymGoESKTerSZIr_8P3DB18T9ENo703E8tThMQZcD8B3F/exec";

  const LINES = ["SOCIETY LINE", "SILVER LINE", "GOLDEN LINE"];
  const LINE_SHORT = {
    "SOCIETY LINE": "સોસાયટી",
    "SILVER LINE": "સિલ્વર",
    "GOLDEN LINE": "ગોલ્ડન",
  };
  const STAFF = {
    STAFF01: { id: "STAFF01", name: "SANDIP (માલિક)", gu: "સંદીપ", role: "owner", line: "GOLDEN LINE" },
    STAFF02: { id: "STAFF02", name: "PANKAJ", gu: "પંકજ", role: "worker", line: "SILVER LINE" },
    STAFF03: { id: "STAFF03", name: "NAKUL", gu: "નકુલ", role: "worker", line: "SOCIETY LINE" },
  };
  const PAPERS = ["GJ", "DB", "S", "TIMES", "ET", "MITR"];
  const ACCENTS = ["#0F4C81", "#15803D", "#DC2626", "#7C3AED", "#EA580C", "#0F766E", "#BE185D", "#B45309", "#4338CA"];
  const QUOTES = [
    "સફળતા દરરોજના નાના પ્રયત્નોથી મળે છે.",
    "સકારાત્મક વિચાર એ જ આજના દિવસની સૌથી મોટી શક્તિ છે.",
    "મહેનતનું ફળ હંમેશા મીઠું હોય છે.",
    "આજનું કામ આજે જ — એ જ આગળ વધવાનો મંત્ર છે.",
    "ધૈર્ય અને વિશ્વાસથી દરેક મુશ્કેલી સરળ બને છે.",
  ];

  const state = {
    selectedLoginStaff: "STAFF01",
    user: null,
    password: "",
    activeLine: "GOLDEN LINE",
    version: 0,
    db: null,
    entryMode: "NEW",
    toggleAction: "બંધ",
    historyFilter: "ALL",
    quoteIdx: 0,
    pendingWaText: "",
  };

  const $ = (id) => document.getElementById(id);

  function todayIso() {
    const d = new Date();
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, "0");
    const day = String(d.getDate()).padStart(2, "0");
    return `${y}-${m}-${day}`;
  }

  function genId() {
    return Math.random().toString(16).slice(2, 10);
  }

  function showToast(msg, isError = false) {
    const el = $("toast");
    el.textContent = msg;
    el.className = "toast" + (isError ? " error" : "");
    clearTimeout(showToast._t);
    showToast._t = setTimeout(() => el.classList.add("hidden"), 2800);
  }

  function setSyncBusy(busy) {
    $("sync-indicator").classList.toggle("busy", busy);
  }

  function normalizePlaceKey(line, type, name) {
    return `${(line || "").trim().toLowerCase()}|${(type || "building").trim().toLowerCase()}|${(name || "").trim().replace(/\s+/g, " ").toLowerCase()}`;
  }

  function dedupeBuildings(buildings) {
    const map = new Map();
    for (const b of buildings || []) {
      const k = normalizePlaceKey(b.lineName, b.type, b.buildingName);
      if (!map.has(k)) {
        map.set(k, b);
      } else if ((!map.get(k).wings || map.get(k).wings.length === 0) && b.wings && b.wings.length > 0) {
        map.set(k, { ...map.get(k), wings: b.wings });
      }
    }
    return Array.from(map.values());
  }

  function canonicalIdMap(buildings) {
    const first = new Map();
    const out = new Map();
    for (const b of buildings || []) {
      const k = normalizePlaceKey(b.lineName, b.type, b.buildingName);
      if (!first.has(k)) first.set(k, b.buildingId);
      out.set(b.buildingId, first.get(k));
    }
    return out;
  }

  function wingOfHouse(house) {
    const m = String(house || "").trim().toUpperCase().match(/^([A-Z]+\d*|\d+)-/);
    return m ? m[1] : "";
  }

  function entryPapers(e) {
    if (Array.isArray(e.stopPapers) && e.stopPapers.length) return e.stopPapers;
    if (Array.isArray(e.papersList) && e.papersList.length) return e.papersList;
    return PAPERS.filter((p) => Number(e[p] || 0) > 0);
  }

  function isStopped(e) {
    return String(e.status || "").toLowerCase().includes("stop") || String(e.status || "").includes("બંધ");
  }

  async function apiPost(payload) {
    setSyncBusy(true);
    try {
      const resp = await fetch(SYNC_URL, {
        method: "POST",
        headers: { "Content-Type": "text/plain;charset=utf-8" },
        body: JSON.stringify(payload),
      });
      const data = await resp.json();
      if (data.error) {
        if (data.error === "auth") throw new Error("પાસવર્ડ ખોટો છે");
        if (data.error === "locked") throw new Error("ઘણી વાર ખોટો પાસવર્ડ — 15 મિનિટ પછી પ્રયત્ન કરો");
        throw new Error(data.error);
      }
      return data;
    } finally {
      setSyncBusy(false);
    }
  }

  async function pullDb(showMsg = false) {
    const data = await apiPost({ action: "pull", user: state.user.id, pw: state.password });
    state.version = Number(data.v || 0);
    state.db = data.data || {};
    state.db.buildings = state.db.buildings || [];
    state.db.paperEntries = state.db.paperEntries || [];
    $("last-sync-text").textContent = "સિંક: " + new Date().toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" });
    renderAll();
    if (showMsg) showToast("Google Sheet સિંક પૂર્ણ ✓");
  }

  async function pushDb() {
    const res = await apiPost({
      action: "push",
      user: state.user.id,
      pw: state.password,
      base: state.version,
      data: state.db,
    });
    if (res.conflict) {
      await pullDb(false);
      showToast("બીજા ફોનથી ફેરફાર થયો — નવો ડેટા લાવ્યો", true);
      return false;
    }
    state.version = Number(res.v || state.version + 1);
    $("last-sync-text").textContent = "સેવ: " + new Date().toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" });
    return true;
  }

  function computeLineTotals() {
    const entries = state.db?.paperEntries || [];
    const today = todayIso();
    const out = {};
    for (const line of LINES) {
      const counts = Object.fromEntries(PAPERS.map((p) => [p, 0]));
      const lineEntries = entries
        .map((e, idx) => ({ e, idx }))
        .filter((x) => x.e.lineName === line && x.e.entryDate && x.e.entryDate <= today)
        .sort((a, b) => (a.e.entryDate !== b.e.entryDate ? a.e.entryDate.localeCompare(b.e.entryDate) : b.idx - a.idx));

      const houseState = new Map();
      for (const { e } of lineEntries) {
        const key = `${e.buildingId}|${e.houseNumber}`;
        if (!houseState.has(key)) houseState.set(key, {});
        const st = houseState.get(key);
        const stopped = isStopped(e);
        for (const p of entryPapers(e)) st[p] = !stopped;
      }
      for (const st of houseState.values()) {
        for (const p of PAPERS) {
          if (st[p]) counts[p]++;
        }
      }
      out[line] = counts;
    }
    return out;
  }

  function lineRowClass(line) {
    if (line.includes("GOLDEN")) return "line-row-golden";
    if (line.includes("SILVER")) return "line-row-silver";
    if (line.includes("SOCIETY")) return "line-row-society";
    return "";
  }

  function renderDashboard() {
    const totals = computeLineTotals();
    const tbody = $("totals-tbody");
    tbody.innerHTML = "";
    const grand = Object.fromEntries(PAPERS.map((p) => [p, 0]));

    for (const line of LINES) {
      const c = totals[line];
      let sum = 0;
      const tr = document.createElement("tr");
      tr.className = lineRowClass(line);
      const tdName = document.createElement("td");
      tdName.textContent = LINE_SHORT[line] || line;
      tr.appendChild(tdName);
      for (const p of PAPERS) {
        const val = c[p] || 0;
        sum += val;
        grand[p] += val;
        const td = document.createElement("td");
        td.textContent = val;
        td.className = `cat-${p.toLowerCase()}`;
        tr.appendChild(td);
      }
      const tdSum = document.createElement("td");
      tdSum.textContent = sum;
      tr.appendChild(tdSum);
      tbody.appendChild(tr);
    }

    const totalTr = document.createElement("tr");
    const thTot = document.createElement("td");
    thTot.textContent = "કુલ";
    totalTr.appendChild(thTot);
    let grandSum = 0;
    for (const p of PAPERS) {
      grandSum += grand[p];
      const td = document.createElement("td");
      td.textContent = grand[p];
      td.className = `cat-${p.toLowerCase()}`;
      totalTr.appendChild(td);
    }
    const tdAll = document.createElement("td");
    tdAll.textContent = grandSum;
    totalTr.appendChild(tdAll);
    tbody.appendChild(totalTr);

    // Today's entries
    const today = todayIso();
    const todays = (state.db?.paperEntries || []).filter(
      (e) => e.entryDate === today && e.lineName === state.activeLine
    );
    $("today-count-badge").textContent = String(todays.length);
    const list = $("today-entries-list");
    list.innerHTML = "";
    if (!todays.length) {
      const p = document.createElement("p");
      p.className = "muted small";
      p.textContent = "આજે આ લાઇનમાં હજુ કોઈ એન્ટ્રી નથી.";
      list.appendChild(p);
      return;
    }
    todays.slice(0, 25).forEach((e) => list.appendChild(buildEntryCard(e)));
  }

  function formatWaMessage(buildingName, buildingType, house, papers, stopped, dateStr, resumeStr) {
    const placeLabel = buildingType === "society" ? "સોસાયટી" : buildingType === "shop" ? "દુકાન" : "બિલ્ડિંગ";
    const lines = [`${placeLabel}: ${buildingName}`];
    if (buildingType !== "shop" && house) lines.push(`મકાન નં.: ${house}`);
    if (papers.length) lines.push(`પેપર: ${papers.join(", ")}`);
    if (stopped) {
      if (dateStr) lines.push(`બંધ કરવાની તારીખ: ${dateStr}`);
      if (resumeStr) lines.push(`શરૂ કરવાની તારીખ: ${resumeStr}`);
    } else if (dateStr) {
      lines.push(`શરૂ કરવાની તારીખ: ${dateStr}`);
    }
    return lines.join("\n");
  }

  function openWaModal(text) {
    state.pendingWaText = text;
    $("wa-preview").textContent = text;
    const gLabel = (state.db?.lockedWhatsAppGroupLabel || "").trim();
    const gLink = (state.db?.lockedWhatsAppGroupLink || "").trim();
    const hasGroup = gLink.startsWith("https://chat.whatsapp.com/");
    $("wa-group-note").textContent = hasGroup
      ? `🔒 લોક કરેલું ગ્રુપ: ${gLabel || "WhatsApp ગ્રુપ"}`
      : "કોઈ ગ્રુપ લોક નથી — WhatsApp સીધું મેસેજ સાથે ખુલશે.";
    $("wa-open-group-btn").classList.toggle("hidden", !hasGroup);
    $("wa-modal").classList.remove("hidden");
  }

  function buildEntryCard(e) {
    const stopped = isStopped(e);
    const papers = entryPapers(e);
    const div = document.createElement("div");
    div.className = "entry-item " + (stopped ? "stopped" : "active");

    const left = document.createElement("div");
    const title = document.createElement("div");
    title.className = "entry-title";
    title.textContent = `${e.buildingName || ""} ${e.houseNumber ? "· " + e.houseNumber : ""}`;
    const meta = document.createElement("div");
    meta.className = "entry-meta";
    meta.textContent = `${stopped ? "⛔ બંધ" : "✅ ચાલુ"} · ${papers.join(", ")} · ${e.entryDate || ""}`;
    left.append(title, meta);

    const actions = document.createElement("div");
    actions.className = "entry-actions";
    const waBtn = document.createElement("button");
    waBtn.type = "button";
    waBtn.className = "mini-btn";
    waBtn.title = "WhatsApp";
    waBtn.textContent = "📤";
    waBtn.onclick = () => {
      const b = (state.db?.buildings || []).find((x) => x.buildingId === e.buildingId);
      openWaModal(formatWaMessage(e.buildingName || "", b?.type || "building", e.houseNumber || "", papers, stopped, e.entryDate || "", ""));
    };
    const delBtn = document.createElement("button");
    delBtn.type = "button";
    delBtn.className = "mini-btn";
    delBtn.title = "Delete";
    delBtn.textContent = "🗑️";
    delBtn.onclick = async () => {
      if (!confirm(`${e.buildingName} ${e.houseNumber} (${e.entryDate}) કાઢી નાખવું છે?`)) return;
      state.db.paperEntries = (state.db.paperEntries || []).filter((x) => x.entryId !== e.entryId);
      renderAll();
      try {
        await pushDb();
        showToast("એન્ટ્રી કાઢી નાખી ✓");
      } catch (err) {
        showToast(err.message, true);
      }
    };
    actions.append(waBtn, delBtn);
    div.append(left, actions);
    return div;
  }

  function renderEntryFormOptions() {
    const type = $("entry-type").value;
    const allPlaces = dedupeBuildings(state.db?.buildings || []).filter(
      (b) => b.lineName === state.activeLine && (state.entryMode === "TOGGLE" || (b.type || "building") === type)
    );
    const sel = $("entry-building");
    const prev = sel.value;
    sel.innerHTML = "";
    for (const b of allPlaces) {
      const opt = document.createElement("option");
      opt.value = b.buildingId;
      opt.textContent = b.buildingName;
      sel.appendChild(opt);
    }
    if (prev && allPlaces.some((b) => b.buildingId === prev)) sel.value = prev;
    renderWingOptions();
  }

  function renderWingOptions() {
    const bid = $("entry-building").value;
    const b = (state.db?.buildings || []).find((x) => x.buildingId === bid);
    const isShop = b?.type === "shop";
    const isSoc = b?.type === "society";
    $("wing-group").classList.toggle("hidden", isShop);
    $("house-group").classList.toggle("hidden", isShop);
    $("wing-label").textContent = isSoc ? "ગલી" : "વિંગ";

    const wSel = $("entry-wing");
    wSel.innerHTML = "";
    const def = document.createElement("option");
    def.value = "";
    def.textContent = isSoc ? "બધી ગલી" : "વિંગ વગર";
    wSel.appendChild(def);

    let wings = [];
    if (state.entryMode === "NEW") {
      wings = Array.isArray(b?.wings) ? [...new Set(b.wings)] : [];
    } else {
      const cMap = canonicalIdMap(state.db?.buildings || []);
      const canon = cMap.get(bid) || bid;
      const hs = (state.db?.paperEntries || []).filter((e) => (cMap.get(e.buildingId) || e.buildingId) === canon);
      wings = [...new Set(hs.map((e) => wingOfHouse(e.houseNumber)).filter(Boolean))];
    }
    wings.sort().forEach((w) => {
      const opt = document.createElement("option");
      opt.value = w;
      opt.textContent = w;
      wSel.appendChild(opt);
    });
  }

  function renderHistory() {
    const q = $("history-search").value.trim().toLowerCase();
    const cMap = canonicalIdMap(state.db?.buildings || []);
    const entries = (state.db?.paperEntries || []).filter((e) => {
      if (e.lineName !== state.activeLine) return false;
      if (state.historyFilter === "NEW" && (isStopped(e) || e.remark === "TOGGLE")) return false;
      if (state.historyFilter === "TOGGLE" && !(isStopped(e) || e.remark === "TOGGLE")) return false;
      if (q) {
        const hay = `${e.buildingName || ""} ${e.houseNumber || ""} ${e.custName || ""}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });

    const list = $("history-list");
    list.innerHTML = "";
    if (!entries.length) {
      const p = document.createElement("p");
      p.className = "muted small";
      p.textContent = "કોઈ એન્ટ્રી મળી નથી.";
      list.appendChild(p);
      return;
    }

    const grouped = new Map();
    for (const e of entries) {
      const bid = cMap.get(e.buildingId) || e.buildingId;
      if (!grouped.has(bid)) grouped.set(bid, { name: e.buildingName || bid, items: [] });
      grouped.get(bid).items.push(e);
    }
    for (const g of grouped.values()) {
      const head = document.createElement("div");
      head.className = "card";
      const h = document.createElement("h2");
      h.textContent = `🏢 ${g.name} (${g.items.length})`;
      head.appendChild(h);
      const inner = document.createElement("div");
      inner.className = "stack-list";
      inner.style.marginTop = "8px";
      g.items.slice(0, 40).forEach((e) => inner.appendChild(buildEntryCard(e)));
      head.appendChild(inner);
      list.appendChild(head);
    }
  }

  function renderDirectory() {
    const places = dedupeBuildings(state.db?.buildings || []).filter((b) => b.lineName === state.activeLine);
    const list = $("directory-list");
    list.innerHTML = "";
    if (!places.length) {
      const p = document.createElement("p");
      p.className = "muted small";
      p.textContent = "આ લાઇનમાં હજુ કોઈ બિલ્ડિંગ કે સોસાયટી નથી.";
      list.appendChild(p);
      return;
    }
    for (const b of places) {
      const div = document.createElement("div");
      div.className = "place-item";
      const icon = b.type === "society" ? "🏘️" : b.type === "shop" ? "🏪" : "🏢";
      const left = document.createElement("div");
      const t = document.createElement("div");
      t.className = "entry-title";
      t.textContent = `${icon} ${b.buildingName}`;
      const m = document.createElement("div");
      m.className = "entry-meta";
      m.textContent = b.wings && b.wings.length ? `વિંગ / ગલી: ${b.wings.join(", ")}` : "વિંગ વગર";
      left.append(t, m);
      div.appendChild(left);
      list.appendChild(div);
    }
  }

  function renderSettings() {
    const gLabel = (state.db?.lockedWhatsAppGroupLabel || "").trim();
    const gLink = (state.db?.lockedWhatsAppGroupLink || "").trim();
    $("locked-group-info").textContent = gLink
      ? `🔒 લોક કરેલું WhatsApp ગ્રુપ: ${gLabel || "WhatsApp ગ્રુપ"} (ફક્ત નકુલ Android એપમાં બદલી શકે)`
      : "🔒 હજુ WhatsApp ગ્રુપ લોક નથી (નકુલ Android એપ → Settings માંથી લોક કરી શકે)";
  }

  function renderHeader() {
    $("header-user-badge").textContent = state.user?.gu || "";
    $("header-line-badge").textContent = LINE_SHORT[state.activeLine] || state.activeLine;
    $("btn-line-switch").classList.toggle("hidden", state.user?.id !== "STAFF03");
  }

  function renderAll() {
    if (!state.db || !state.user) return;
    renderHeader();
    renderDashboard();
    renderEntryFormOptions();
    renderHistory();
    renderDirectory();
    renderSettings();
  }

  function switchTab(tab) {
    document.querySelectorAll(".tab-panel").forEach((el) => el.classList.remove("active"));
    $(`tab-${tab}`).classList.add("active");
    document.querySelectorAll(".nav-item").forEach((el) => {
      el.classList.toggle("active", el.dataset.tab === tab);
    });
  }

  function updateEntryModeUI() {
    const isToggle = state.entryMode === "TOGGLE";
    $("toggle-action-row").classList.toggle("hidden", !isToggle);
    const showResume = isToggle && state.toggleAction === "બંધ";
    $("resume-date-group").classList.toggle("hidden", !showResume);
    $("entry-date-label").textContent = !isToggle
      ? "શરૂ કરવાની તારીખ (નવી એન્ટ્રી)"
      : state.toggleAction === "બંધ"
        ? "બંધ કરવાની તારીખ (એક તારીખ પૂરતી)"
        : "ફરી ચાલુ કરવાની તારીખ";
    document.querySelectorAll(".mode-btn").forEach((b) => b.classList.toggle("active", b.dataset.mode === state.entryMode));
    renderEntryFormOptions();
  }

  function initPaperCheckboxes() {
    const wrap = $("paper-checkboxes");
    wrap.innerHTML = "";
    for (const p of PAPERS) {
      const lbl = document.createElement("label");
      lbl.className = "paper-check";
      const cb = document.createElement("input");
      cb.type = "checkbox";
      cb.value = p;
      cb.onchange = () => lbl.classList.toggle("checked", cb.checked);
      const sp = document.createElement("span");
      sp.textContent = p;
      sp.className = `cat-${p.toLowerCase()}`;
      lbl.append(cb, sp);
      wrap.appendChild(lbl);
    }
  }

  function applyLocalPrefs() {
    const theme = localStorage.getItem("preet_web_theme") || "light";
    document.body.className = theme === "light" ? "" : `theme-${theme}`;
    document.querySelectorAll(".theme-btn").forEach((b) => b.classList.toggle("active", b.dataset.theme === theme));

    const accent = localStorage.getItem("preet_web_accent") || "#0F4C81";
    document.documentElement.style.setProperty("--accent", accent);
    document.querySelectorAll(".swatch").forEach((s) => s.classList.toggle("active", s.dataset.color === accent));

    const fs = Number(localStorage.getItem("preet_web_font") || "100");
    document.documentElement.style.setProperty("--font-scale", String(fs / 100));
    $("font-size-slider").value = String(fs);
    $("font-size-val").textContent = `${fs}%`;
  }

  function initSwatches() {
    const row = $("accent-swatches");
    row.innerHTML = "";
    for (const color of ACCENTS) {
      const b = document.createElement("button");
      b.type = "button";
      b.className = "swatch";
      b.dataset.color = color;
      b.style.background = color;
      b.onclick = () => {
        localStorage.setItem("preet_web_accent", color);
        applyLocalPrefs();
      };
      row.appendChild(b);
    }
  }

  // Event wiring
  document.querySelectorAll(".staff-pill").forEach((btn) => {
    btn.onclick = () => {
      state.selectedLoginStaff = btn.dataset.staff;
      document.querySelectorAll(".staff-pill").forEach((b) => b.classList.toggle("active", b === btn));
    };
  });

  $("toggle-pw").onclick = () => {
    const inp = $("login-password");
    inp.type = inp.type === "password" ? "text" : "password";
  };

  $("login-form").onsubmit = async (e) => {
    e.preventDefault();
    const pw = $("login-password").value.trim();
    const errEl = $("login-error");
    errEl.classList.add("hidden");
    $("login-btn").disabled = true;
    $("login-btn-text").textContent = "લોગિન થઈ રહ્યું છે...";
    try {
      const userObj = STAFF[state.selectedLoginStaff];
      state.user = userObj;
      state.password = pw;
      state.activeLine = userObj.line;
      await pullDb(false);
      $("login-view").classList.add("hidden");
      $("main-view").classList.remove("hidden");
      showToast(`સ્વાગત છે ${userObj.gu} ✓`);
    } catch (err) {
      state.user = null;
      state.password = "";
      errEl.textContent = err.message || "લોગિન નિષ્ફળ ગયું";
      errEl.classList.remove("hidden");
    } finally {
      $("login-btn").disabled = false;
      $("login-btn-text").textContent = "લોગિન કરો";
    }
  };

  document.querySelectorAll(".nav-item").forEach((btn) => {
    btn.onclick = () => switchTab(btn.dataset.tab);
  });

  $("btn-settings-open").onclick = () => switchTab("settings");
  $("btn-refresh").onclick = () => pullDb(true).catch((err) => showToast(err.message, true));
  $("btn-sync-now").onclick = () => pullDb(true).catch((err) => showToast(err.message, true));
  $("btn-logout").onclick = () => {
    state.user = null;
    state.password = "";
    state.db = null;
    $("login-password").value = "";
    $("main-view").classList.add("hidden");
    $("login-view").classList.remove("hidden");
  };

  $("quote-banner").onclick = () => {
    state.quoteIdx = (state.quoteIdx + 1) % QUOTES.length;
    $("quote-text").textContent = QUOTES[state.quoteIdx];
  };

  document.querySelectorAll(".mode-btn").forEach((btn) => {
    btn.onclick = () => {
      state.entryMode = btn.dataset.mode;
      updateEntryModeUI();
    };
  });

  document.querySelectorAll(".pill-btn").forEach((btn) => {
    btn.onclick = () => {
      state.toggleAction = btn.dataset.action;
      document.querySelectorAll(".pill-btn").forEach((b) => b.classList.toggle("active", b === btn));
      updateEntryModeUI();
    };
  });

  $("entry-type").onchange = renderEntryFormOptions;
  $("entry-building").onchange = renderWingOptions;

  $("entry-form").onsubmit = async (e) => {
    e.preventDefault();
    const bid = $("entry-building").value;
    const b = (state.db?.buildings || []).find((x) => x.buildingId === bid);
    if (!b) return showToast("પહેલા બિલ્ડિંગ / સોસાયટી પસંદ કરો", true);

    const papers = Array.from(document.querySelectorAll("#paper-checkboxes input:checked")).map((c) => c.value);
    if (!papers.length) return showToast("ઓછામાં ઓછું એક પેપર પસંદ કરો", true);

    const isStop = state.entryMode === "TOGGLE" && state.toggleAction === "બંધ";
    const entryDate = $("entry-date").value;
    const resumeDate = isStop ? $("resume-date").value : "";
    if (isStop && !entryDate && !resumeDate) {
      return showToast("બંધ અથવા ફરી ચાલુ કરવાની ઓછામાં ઓછી એક તારીખ પસંદ કરો", true);
    }
    if (!isStop && !entryDate) {
      return showToast("તારીખ પસંદ કરો", true);
    }

    const wing = $("entry-wing").value;
    const rawHouse = b.type === "shop" ? b.buildingName : $("entry-house").value.trim();
    if (!rawHouse) return showToast("મકાન નંબર લખો", true);

    const houses = b.type === "shop" ? [b.buildingName] : rawHouse.split(/[,;\n]+/).map((h) => h.trim().toUpperCase()).filter(Boolean).map((h) => (wing && !h.includes("-") ? `${wing}-${h}` : h));
    const custName = $("entry-cust-name").value.trim();
    const custMobile = $("entry-cust-mobile").value.trim();

    for (const h of houses) {
      if (isStop && entryDate) {
        const rec = {
          entryId: genId(),
          entryDate,
          staffId: state.user.id,
          workerName: state.user.name,
          lineName: state.activeLine,
          buildingId: b.buildingId,
          buildingName: b.buildingName,
          houseNumber: h,
          totalPapers: papers.length,
          status: "બંધ",
          stopPapers: papers,
          papersList: papers,
          custName,
          custMobile,
          remark: "TOGGLE",
          createdAt: new Date().toISOString(),
        };
        PAPERS.forEach((p) => (rec[p] = 0));
        state.db.paperEntries.unshift(rec);
      }
      if (!isStop || resumeDate) {
        const recDate = isStop ? resumeDate : entryDate;
        const rec = {
          entryId: genId(),
          entryDate: recDate,
          staffId: state.user.id,
          workerName: state.user.name,
          lineName: state.activeLine,
          buildingId: b.buildingId,
          buildingName: b.buildingName,
          houseNumber: h,
          totalPapers: papers.length,
          status: "ચાલુ",
          stopPapers: [],
          papersList: papers,
          custName,
          custMobile,
          remark: state.entryMode === "TOGGLE" ? "TOGGLE" : "",
          createdAt: new Date().toISOString(),
        };
        PAPERS.forEach((p) => (rec[p] = papers.includes(p) ? 1 : 0));
        state.db.paperEntries.unshift(rec);
      }
    }

    renderAll();
    try {
      await pushDb();
      showToast("એન્ટ્રી Google Sheet માં સેવ થઈ ✓");
      openWaModal(formatWaMessage(b.buildingName, b.type || "building", houses.join(", "), papers, isStop, entryDate, resumeDate));
      $("entry-house").value = "";
      $("resume-date").value = "";
      $("entry-cust-name").value = "";
      $("entry-cust-mobile").value = "";
      document.querySelectorAll("#paper-checkboxes input").forEach((c) => {
        c.checked = false;
        c.parentElement.classList.remove("checked");
      });
    } catch (err) {
      showToast(err.message, true);
    }
  };

  $("history-search").oninput = renderHistory;
  document.querySelectorAll(".filter-btn").forEach((btn) => {
    btn.onclick = () => {
      const f = btn.dataset.filter;
      state.historyFilter = state.historyFilter === f ? "ALL" : f;
      document.querySelectorAll(".filter-btn").forEach((b) => b.classList.toggle("active", b.dataset.filter === state.historyFilter));
      renderHistory();
    };
  });

  $("add-place-form").onsubmit = async (e) => {
    e.preventDefault();
    const type = $("new-place-type").value;
    const name = $("new-place-name").value.trim();
    const wings = $("new-place-wings").value.split(/[,;\s]+/).map((w) => w.trim().toUpperCase()).filter(Boolean);
    if (!name) return;
    const key = normalizePlaceKey(state.activeLine, type, name);
    if ((state.db.buildings || []).some((b) => normalizePlaceKey(b.lineName, b.type, b.buildingName) === key)) {
      return showToast("આ પહેલેથી જ છે", true);
    }
    state.db.buildings.push({
      buildingId: genId(),
      societyName: "",
      buildingName: name,
      lineName: state.activeLine,
      type,
      totalFloors: type === "building" ? 10 : 1,
      wings,
      remark: "",
    });
    $("new-place-name").value = "";
    $("new-place-wings").value = "";
    renderAll();
    try {
      await pushDb();
      showToast(`${name} ઉમેરાયું ✓`);
    } catch (err) {
      showToast(err.message, true);
    }
  };

  // Theme controls
  document.querySelectorAll(".theme-btn").forEach((btn) => {
    btn.onclick = () => {
      localStorage.setItem("preet_web_theme", btn.dataset.theme);
      applyLocalPrefs();
    };
  });
  $("font-size-slider").oninput = (e) => {
    localStorage.setItem("preet_web_font", e.target.value);
    applyLocalPrefs();
  };

  // WhatsApp modal
  $("wa-send-btn").onclick = () => {
    const url = "https://api.whatsapp.com/send?text=" + encodeURIComponent(state.pendingWaText);
    window.open(url, "_blank", "noopener");
    $("wa-modal").classList.add("hidden");
  };
  $("wa-open-group-btn").onclick = () => {
    const gLink = (state.db?.lockedWhatsAppGroupLink || "").trim();
    if (gLink.startsWith("https://chat.whatsapp.com/")) {
      window.open(gLink, "_blank", "noopener");
    }
  };
  $("wa-close-btn").onclick = () => $("wa-modal").classList.add("hidden");

  // Line switcher (Nakul)
  $("btn-line-switch").onclick = () => $("line-modal").classList.remove("hidden");
  $("line-close-btn").onclick = () => $("line-modal").classList.add("hidden");
  document.querySelectorAll(".line-pick-btn").forEach((btn) => {
    btn.onclick = () => {
      state.activeLine = btn.dataset.line;
      $("line-modal").classList.add("hidden");
      renderAll();
    };
  });

  // Init
  $("entry-date").value = todayIso();
  initPaperCheckboxes();
  initSwatches();
  applyLocalPrefs();
})();
