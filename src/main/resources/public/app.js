let appState = null;

async function api(path, method = "GET", body = null) {
  const opts = { method, headers: {} };
  if (body !== null) {
    opts.headers["Content-Type"] = "application/json";
    opts.body = JSON.stringify(body);
  }
  const res = await fetch(path, opts);
  const data = await res.json();
  if (!res.ok) {
    showToast(data.error || "Request failed");
    throw new Error(data.error || "Request failed");
  }
  return data;
}

function showToast(msg) {
  const el = document.getElementById("toast");
  el.textContent = msg;
  el.classList.remove("hidden");
  setTimeout(() => el.classList.add("hidden"), 3200);
}

async function init() {
  const catalog = await api("/api/catalog");
  populateSelect("destinationSelect", catalog.destinations.map(d => ({ value: d.code, label: d.name })));
  populateSelect("seasonSelect", catalog.seasons.map(s => ({ value: s, label: s })));
  populateSelect("purposeSelect", catalog.purposes.map(p => ({ value: p, label: p })));
  populateSelect("airlineSelect", catalog.airlineTiers.map(a => ({ value: a.tierCode, label: a.tierName })));

  appState = await api("/api/state");
  syncTripForm(appState.trip);
  render();
  wireEvents();
}

function populateSelect(id, options) {
  const sel = document.getElementById(id);
  sel.innerHTML = options.map(o => `<option value="${o.value}">${o.label}</option>`).join("");
}

function syncTripForm(trip) {
  document.getElementById("destinationSelect").value = trip.destination.code;
  document.getElementById("seasonSelect").value = trip.season;
  document.getElementById("purposeSelect").value = trip.purpose;
  document.getElementById("durationInput").value = trip.durationDays;
  document.getElementById("airlineSelect").value = trip.airlinePolicy.tierCode;
}

function wireEvents() {
  document.getElementById("tripForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    appState = await api("/api/trip", "POST", {
      destinationCode: document.getElementById("destinationSelect").value,
      season: document.getElementById("seasonSelect").value,
      purpose: document.getElementById("purposeSelect").value,
      durationDays: parseInt(document.getElementById("durationInput").value, 10) || 5,
      airlineTier: document.getElementById("airlineSelect").value
    });
    render();
  });

  document.getElementById("addItemForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const tags = Array.from(document.querySelectorAll('input[name="itemTag"]:checked')).map(c => c.value);
    appState = await api("/api/items", "POST", {
      name: document.getElementById("itemName").value,
      category: "Custom",
      weightKg: parseFloat(document.getElementById("itemWeight").value) || 0,
      volumeL: parseFloat(document.getElementById("itemVolume").value) || 0,
      liquidMl: parseInt(document.getElementById("itemLiquidMl").value, 10) || 0,
      tags,
      targetBagId: "UNPACKED"
    });
    document.getElementById("addItemForm").reset();
    document.getElementById("itemWeight").value = "0.5";
    document.getElementById("itemVolume").value = "1.0";
    document.getElementById("itemLiquidMl").value = "0";
    render();
  });

  setupDropZone(document.getElementById("unpackedDropZone"));
}

function setupDropZone(zone) {
  zone.addEventListener("dragover", (e) => {
    e.preventDefault();
    zone.classList.add("drag-over");
  });
  zone.addEventListener("dragleave", (e) => {
    if (!zone.contains(e.relatedTarget)) {
      zone.classList.remove("drag-over");
    }
  });
  zone.addEventListener("drop", async (e) => {
    e.preventDefault();
    zone.classList.remove("drag-over");
    const itemId = e.dataTransfer.getData("text/plain");
    const targetId = zone.dataset.containerId;
    if (itemId && targetId) {
      await moveItem(itemId, targetId);
    }
  });
}

async function moveItem(itemId, targetContainerId) {
  appState = await api(`/api/items/${itemId}/move`, "POST", { targetContainerId });
  render();
}

async function editItem(item) {
  const newWeight = prompt(`Edit weight (kg) for "${item.name}":`, item.weightKg);
  if (newWeight === null) return;
  const newVol = prompt(`Edit volume (L) for "${item.name}":`, item.volumeL);
  if (newVol === null) return;
  let newLiquid = item.liquidMl;
  if (item.liquidMl > 0 || (item.tags && item.tags.includes("LIQUID"))) {
    const liqInput = prompt(`Edit liquid volume (ml) for "${item.name}":`, item.liquidMl);
    if (liqInput !== null) newLiquid = parseInt(liqInput, 10) || 0;
  }
  appState = await api(`/api/items/${item.id}`, "PUT", {
    weightKg: parseFloat(newWeight),
    volumeL: parseFloat(newVol),
    liquidMl: newLiquid
  });
  render();
}

async function removeItem(itemId) {
  appState = await api(`/api/items/${itemId}`, "DELETE");
  render();
}

function getItemIcon(item) {
  const tags = item.tags || [];
  const name = (item.name || "").toLowerCase();
  const cat = (item.category || "").toLowerCase();
  if (tags.includes("PROHIBITED_FOOD")) return "🥩";
  if (tags.includes("LITHIUM_BATTERY")) return name.includes("laptop") ? "💻" : name.includes("camera") ? "📷" : "🔋";
  if (tags.includes("LIQUID") || item.liquidMl > 0) return "🧴";
  if (cat.includes("footwear") || name.includes("shoe") || name.includes("boot")) return "👟";
  if (cat.includes("outerwear") || name.includes("coat") || name.includes("jacket")) return "🧥";
  if (cat.includes("clothing") || name.includes("shirt") || name.includes("blazer")) return "👕";
  if (name.includes("passport")) return "🛂";
  if (name.includes("umbrella")) return "☂️";
  if (name.includes("sunglasses")) return "🕶️";
  if (cat.includes("tech")) return "🔌";
  if (cat.includes("outdoor")) return "🧭";
  return "📦";
}

function getTopHardwareSvg(category) {
  if (category === "PERSONAL_ITEM") {
    // Curved backpack carry loop
    return `
      <svg width="76" height="24" viewBox="0 0 76 24" aria-hidden="true">
        <path d="M16 24 C16 6, 60 6, 60 24" fill="none" stroke="#60a5fa" stroke-width="6" stroke-linecap="round"/>
        <path d="M22 24 C22 12, 54 12, 54 24" fill="none" stroke="#1e293b" stroke-width="2"/>
      </svg>
    `;
  }
  const width = category === "CHECKED_BAG" ? 116 : 92;
  const stroke = category === "CHECKED_BAG" ? "#a78bfa" : "#38bdf8";
  // Telescoping pull handle for Carry-On / Checked Spinner
  return `
    <svg width="${width}" height="34" viewBox="0 0 ${width} 34" aria-hidden="true">
      <rect x="14" y="8" width="7" height="26" rx="2" fill="#64748b"/>
      <rect x="${width - 21}" y="8" width="7" height="26" rx="2" fill="#64748b"/>
      <rect x="8" y="2" width="${width - 16}" height="10" rx="5" fill="#1e293b" stroke="${stroke}" stroke-width="2.5"/>
    </svg>
  `;
}

function getBottomHardwareSvg(category) {
  if (category === "PERSONAL_ITEM") {
    // Soft rubber backpack base pads
    return `
      <svg width="34" height="10" viewBox="0 0 34 10" aria-hidden="true">
        <rect x="2" y="0" width="30" height="7" rx="3" fill="#334155"/>
      </svg>
      <svg width="34" height="10" viewBox="0 0 34 10" aria-hidden="true">
        <rect x="2" y="0" width="30" height="7" rx="3" fill="#334155"/>
      </svg>
    `;
  }
  // Dual spinner wheels
  const wheelSvg = `
    <svg width="26" height="22" viewBox="0 0 26 22" aria-hidden="true">
      <rect x="7" y="0" width="12" height="7" rx="2" fill="#475569"/>
      <circle cx="8" cy="14" r="6" fill="#0f172a" stroke="#94a3b8" stroke-width="2"/>
      <circle cx="18" cy="14" r="6" fill="#0f172a" stroke="#94a3b8" stroke-width="2"/>
    </svg>
  `;
  return wheelSvg + wheelSvg;
}

function createItemCard(item, currentContainerId) {
  const card = document.createElement("div");
  card.className = "item-card";
  card.draggable = true;
  card.addEventListener("dragstart", (e) => {
    e.dataTransfer.setData("text/plain", item.id);
  });

  const liquidText = item.liquidMl > 0 ? ` · ${item.liquidMl}ml` : "";
  const tagsHtml = (item.tags || []).map(t => `<span class="tag ${t}">${t.replace("_", " ")}</span>`).join("");

  card.innerHTML = `
    <div class="item-top">
      <div class="item-title-wrap">
        <span class="item-icon">${getItemIcon(item)}</span>
        <span class="item-name" title="${escapeHtml(item.name)}">${escapeHtml(item.name)}</span>
      </div>
      <button class="btn-mini btn-danger" title="Remove">✕</button>
    </div>
    <div class="item-specs">${item.weightKg.toFixed(2)} kg · ${item.volumeL.toFixed(1)} L${liquidText}</div>
    ${tagsHtml ? `<div class="tags-row">${tagsHtml}</div>` : ""}
    <div class="item-actions"></div>
  `;

  card.querySelector(".btn-danger").addEventListener("click", () => removeItem(item.id));

  const actions = card.querySelector(".item-actions");
  const editBtn = document.createElement("button");
  editBtn.className = "btn-mini";
  editBtn.textContent = "Edit Size";
  editBtn.addEventListener("click", () => editItem(item));
  actions.appendChild(editBtn);

  const destinations = [
    { id: "UNPACKED", label: "Unpack" },
    ...appState.trip.luggageContainers.map(b => ({
      id: b.id,
      label: b.category === "PERSONAL_ITEM" ? "→ Backpack" : b.category === "CARRY_ON" ? "→ Carry-On" : "→ Checked"
    }))
  ];

  destinations.forEach(dest => {
    if (dest.id === currentContainerId) return;
    const btn = document.createElement("button");
    btn.className = "btn-mini";
    btn.textContent = dest.label;
    btn.addEventListener("click", () => moveItem(item.id, dest.id));
    actions.appendChild(btn);
  });

  return card;
}

function render() {
  const { trip, findings, advisory } = appState;

  document.getElementById("totalsBadge").textContent =
    `${trip.totalItemsWeightKg.toFixed(1)} kg · ${trip.totalItemsVolumeL.toFixed(1)} L`;

  document.getElementById("airlineBanner").innerHTML =
    `<strong>${trip.airlinePolicy.tierName}</strong> — ${trip.airlinePolicy.description} ` +
    `(Destination: <strong>${trip.destination.name}</strong>, ${trip.season}, ${trip.purpose}, ${trip.durationDays} days)`;

  // Unpacked list
  const unpackedZone = document.getElementById("unpackedDropZone");
  unpackedZone.innerHTML = "";
  if (trip.unpackedItems.length === 0) {
    unpackedZone.innerHTML = `<div class="hint">All items are packed into your luggage!</div>`;
  } else {
    trip.unpackedItems.forEach(item => unpackedZone.appendChild(createItemCard(item, "UNPACKED")));
  }

  // Graphic luggage containers
  const bagsGrid = document.getElementById("bagsGrid");
  bagsGrid.innerHTML = "";
  trip.luggageContainers.forEach(bag => {
    const unit = document.createElement("div");
    unit.className = `luggage-unit ${bag.category} ${bag.overflowing ? "overflow" : ""}`;
    unit.dataset.containerId = bag.id;
    setupDropZone(unit);

    const pctWidth = Math.min(bag.fillPercentage, 100);
    const weightOver = bag.items.length > 0 && bag.totalWeightKg > bag.airlineWeightLimitKg;
    const overflowBadge = bag.overflowing ? `<span class="overflow-badge">Risk of Overflow!</span>` : "";
    const bagEmoji = bag.category === "PERSONAL_ITEM" ? "🎒" : bag.category === "CARRY_ON" ? "🧳" : "💼";

    unit.innerHTML = `
      <div class="luggage-hardware-top">${getTopHardwareSvg(bag.category)}</div>
      <div class="luggage-shell">
        <div class="luggage-fill-backdrop ${bag.capacityStatus}" style="height:${pctWidth}%"></div>
        <div class="luggage-content">
          <div class="bag-header-plate">
            <div class="bag-title">
              <h3>${bagEmoji} ${escapeHtml(bag.name)}</h3>
              ${overflowBadge}
            </div>
            <div class="bag-meta">${bag.dimensions} · ${bag.cabinBag ? "Cabin Bag" : "Checked Hold"}</div>
            <div class="progress-track">
              <div class="progress-fill ${bag.capacityStatus}" style="width:${pctWidth}%"></div>
            </div>
            <div class="bag-stats">
              <span>Vol: ${bag.usedVolumeL.toFixed(1)} / ${bag.maxCapacityL.toFixed(0)} L (${bag.fillPercentage.toFixed(0)}%)</span>
              <span class="${weightOver ? "weight-over" : ""}">Wt: ${bag.totalWeightKg.toFixed(1)} / ${bag.airlineWeightLimitKg.toFixed(0)} kg</span>
            </div>
          </div>
          <div class="luggage-cavity"></div>
        </div>
      </div>
      <div class="luggage-hardware-bottom">${getBottomHardwareSvg(bag.category)}</div>
    `;

    const cavity = unit.querySelector(".luggage-cavity");
    if (bag.items.length === 0) {
      cavity.innerHTML = `
        <div class="empty-bag-prompt">
          <span class="big-icon">${bagEmoji}</span>
          Drag &amp; drop items right into this ${bag.category === "PERSONAL_ITEM" ? "backpack" : "suitcase"}
        </div>
      `;
    } else {
      bag.items.forEach(item => cavity.appendChild(createItemCard(item, bag.id)));
    }
    bagsGrid.appendChild(unit);
  });

  // Advisory card
  const featurePills = (advisory.recommendedFeatures || [])
    .map(f => `<span class="tag">${escapeHtml(f)}</span>`).join("");
  document.getElementById("advisoryBox").innerHTML = `
    <div>Recommended Luggage: <strong>${escapeHtml(advisory.recommendedBagType)}</strong></div>
    ${featurePills ? `<div class="feature-pills">${featurePills}</div>` : ""}
  `;

  // Compliance findings
  const findingsEl = document.getElementById("findingsList");
  if (findings.length === 0) {
    findingsEl.innerHTML = `<div class="finding-ok">All packed bags pass current airline, security, and customs checks!</div>`;
  } else {
    findingsEl.innerHTML = findings.map(f => `
      <div class="finding ${f.severity}">
        <strong>[${f.severity}] ${escapeHtml(f.category)}:</strong> ${escapeHtml(f.message)}
      </div>
    `).join("");
  }

  // Dynamic tips
  const tipsEl = document.getElementById("tipsList");
  tipsEl.innerHTML = (advisory.tips || []).map(t => `<li>${escapeHtml(t)}</li>`).join("");
}

function escapeHtml(str) {
  return String(str).replace(/[&<>"']/g, s => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;"
  }[s]));
}

init();
