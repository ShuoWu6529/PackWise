let appState = null;
let airlineTiersCatalog = [];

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
  airlineTiersCatalog = catalog.airlineTiers || [];
  populateSelect("destinationSelect", catalog.destinations.map(d => ({ value: d.code, label: d.name })));
  populateSelect("seasonSelect", catalog.seasons.map(s => ({ value: s, label: titleCase(s) })));
  populateSelect("purposeSelect", catalog.purposes.map(p => ({ value: p, label: titleCase(p) })));
  populateSelect("airlineSelect", airlineTiersCatalog.map(a => ({
    value: a.tierCode,
    label: `${a.tierName} (${formatAllowanceShort(a)})`
  })));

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

  const itemTypeSelect = document.getElementById("itemTypeSelect");
  const liquidField = document.getElementById("liquidField");
  const batteryField = document.getElementById("batteryField");
  const itemNameInput = document.getElementById("itemName");

  const syncItemTypeFields = () => {
    const type = itemTypeSelect.value;
    liquidField.classList.toggle("hidden", type !== "LIQUID");
    batteryField.classList.toggle("hidden", type !== "BATTERY");
    const placeholders = {
      GENERAL: "e.g. Winter Coat, Sneakers",
      LIQUID: "e.g. Cologne 150ml, Shampoo",
      BATTERY: "e.g. Power Bank, Spare Battery",
      FOOD: "e.g. Beef Jerky, Fresh Fruit"
    };
    itemNameInput.placeholder = placeholders[type] || "Item name";
  };
  itemTypeSelect.addEventListener("change", syncItemTypeFields);
  syncItemTypeFields();

  document.getElementById("addItemForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const itemType = itemTypeSelect.value;
    const tags = document.getElementById("itemFragile").checked ? ["FRAGILE"] : [];
    appState = await api("/api/items", "POST", {
      itemType,
      name: itemNameInput.value,
      category: itemType === "GENERAL" ? "Custom" : titleCase(itemType),
      weightKg: parseFloat(document.getElementById("itemWeight").value) || 0,
      volumeL: parseFloat(document.getElementById("itemVolume").value) || 0,
      liquidMl: itemType === "LIQUID" ? (parseInt(document.getElementById("itemLiquidMl").value, 10) || 0) : 0,
      batteryMah: itemType === "BATTERY" ? (parseInt(document.getElementById("itemBatteryMah").value, 10) || 0) : 0,
      tags,
      targetBagId: "UNPACKED"
    });
    document.getElementById("addItemForm").reset();
    document.getElementById("itemWeight").value = "0.5";
    document.getElementById("itemVolume").value = "1.0";
    document.getElementById("itemLiquidMl").value = "150";
    document.getElementById("itemBatteryMah").value = "20000";
    syncItemTypeFields();
    render();
  });

  setupDropZone(document.getElementById("unpackedDropZone"));

  document.querySelectorAll("[data-add-bag]").forEach(btn => {
    btn.addEventListener("click", async () => {
      appState = await api("/api/luggage", "POST", { category: btn.dataset.addBag });
      render();
    });
  });
}

function formatAllowanceShort(tier) {
  const parts = [];
  if (tier.maxPersonalItems > 0) parts.push(`${tier.maxPersonalItems} Personal`);
  if (tier.maxCarryOns > 0) parts.push(`${tier.maxCarryOns} Carry-On`);
  if (tier.maxCheckedBags > 0) parts.push(`${tier.maxCheckedBags} Checked`);
  return parts.join(" + ");
}

async function removeBag(bagId) {
  appState = await api(`/api/luggage/${bagId}`, "DELETE");
  render();
}

/* ================= DRAG & DROP ================= */

// The item currently being dragged, so drop zones can preview the result before the drop.
let dragState = null;

function setupDropZone(zone) {
  zone.addEventListener("dragover", (e) => {
    e.preventDefault();
    if (e.dataTransfer) e.dataTransfer.dropEffect = "move";
    zone.classList.add("drag-over");
    if (!zone.dataset.previewing) {
      zone.dataset.previewing = "1";
      showDropPreview(zone);
    }
  });
  zone.addEventListener("dragleave", (e) => {
    if (!zone.contains(e.relatedTarget)) {
      zone.classList.remove("drag-over");
      clearDropPreview(zone);
    }
  });
  zone.addEventListener("drop", async (e) => {
    e.preventDefault();
    zone.classList.remove("drag-over");
    clearDropPreview(zone);
    const itemId = e.dataTransfer.getData("text/plain");
    const targetId = zone.dataset.containerId;
    // Dropping back where it came from is a no-op.
    if (dragState && dragState.item.id === itemId && dragState.sourceId === targetId) return;
    if (itemId && targetId) {
      await moveItem(itemId, targetId);
    }
  });
}

function capacityStatus(pct) {
  if (pct > 100) return "OVERFLOW";
  if (pct >= 85) return "TIGHT";
  return "SAFE";
}

/** While an item hovers over a bag, show where its volume and weight would land. */
function showDropPreview(zone) {
  const bag = zone._bag;
  if (!bag || !dragState || dragState.sourceId === bag.id) return;
  const item = dragState.item;

  const volNow = Math.min(bag.fillPercentage, 100);
  const volAfterRaw = ((bag.usedVolumeL + item.volumeL) / bag.maxCapacityL) * 100;
  const volAfter = Math.min(volAfterRaw, 100);
  const volStatus = capacityStatus(volAfterRaw);

  const limit = bag.airlineWeightLimitKg;
  const wtAfterKg = bag.totalWeightKg + item.weightKg;
  const wtNow = limit > 0 ? Math.min((bag.totalWeightKg / limit) * 100, 100) : 0;
  const wtAfter = limit > 0 ? Math.min((wtAfterKg / limit) * 100, 100) : 0;
  const wtStatus = limit > 0 && wtAfterKg > limit ? "OVERFLOW" : wtAfter >= 85 ? "TIGHT" : "SAFE";

  const setPreview = (sel, from, to, status) => {
    const el = zone.querySelector(sel);
    if (!el) return;
    el.style.left = `${from}%`;
    el.style.width = `${Math.max(to - from, 0)}%`;
    el.className = `progress-preview ${status}`;
  };
  setPreview(".meter-vol .progress-preview", volNow, volAfter, volStatus);
  setPreview(".meter-wt .progress-preview", wtNow, wtAfter, wtStatus);

  const worst = volStatus === "OVERFLOW" || wtStatus === "OVERFLOW" ? "OVERFLOW"
    : volStatus === "TIGHT" || wtStatus === "TIGHT" ? "TIGHT" : "SAFE";
  const verdict = { OVERFLOW: "Won't fit", TIGHT: "Tight fit", SAFE: "Fits" }[worst];
  const forecast = zone.querySelector(".drop-forecast");
  if (forecast) {
    forecast.className = `drop-forecast ${worst}`;
    forecast.innerHTML = `<strong>${verdict}</strong> · after drop ${(bag.usedVolumeL + item.volumeL).toFixed(1)} / ${bag.maxCapacityL.toFixed(0)} L · ${wtAfterKg.toFixed(1)} / ${limit.toFixed(0)} kg`;
  }
}

function clearDropPreview(zone) {
  delete zone.dataset.previewing;
  zone.querySelectorAll(".progress-preview").forEach(el => { el.style.width = "0"; });
  const forecast = zone.querySelector(".drop-forecast");
  if (forecast) forecast.className = "drop-forecast";
}

function endDrag() {
  dragState = null;
  document.body.classList.remove("is-dragging");
  document.querySelectorAll(".item-card.dragging").forEach(el => el.classList.remove("dragging"));
  document.querySelectorAll(".drag-over").forEach(el => el.classList.remove("drag-over"));
  document.querySelectorAll("[data-previewing]").forEach(clearDropPreview);
}

/* ================= ITEM ACTIONS ================= */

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
  if (item.itemType === "LIQUID" || item.liquidMl > 0) {
    const liqInput = prompt(`Edit liquid volume (ml) for "${item.name}":`, item.liquidMl);
    if (liqInput !== null) newLiquid = parseInt(liqInput, 10) || 0;
  }
  let newBatteryMah = item.batteryMah || null;
  if (item.itemType === "BATTERY" || item.batteryMah > 0) {
    const mahInput = prompt(`Edit battery capacity (mAh) for "${item.name}" (max 27,000 mAh):`, item.batteryMah || 20000);
    if (mahInput !== null) newBatteryMah = parseInt(mahInput, 10) || 0;
  }
  appState = await api(`/api/items/${item.id}`, "PUT", {
    weightKg: parseFloat(newWeight),
    volumeL: parseFloat(newVol),
    liquidMl: newLiquid,
    batteryMah: newBatteryMah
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


const BAG_SHORT_LABELS = {
  PERSONAL_ITEM: "Backpack",
  CARRY_ON: "Carry-on",
  CHECKED_BAG: "Checked"
};

const TAG_LABELS = {
  LIQUID: "Liquid",
  LITHIUM_BATTERY: "Li-ion",
  PROHIBITED_FOOD: "Meat / produce",
  FRAGILE: "Fragile",
  ESSENTIAL: "Essential"
};

const SEVERITY_LABELS = {
  PROHIBITED: "Prohibited",
  ERROR: "Error",
  WARNING: "Warning",
  TIP: "Tip"
};

const SEVERITY_RANK = { PROHIBITED: 4, ERROR: 3, WARNING: 2, TIP: 1 };

function titleCase(str) {
  return String(str).toLowerCase().replace(/_/g, " ").replace(/\b\w/g, c => c.toUpperCase());
}

function tagLabel(tag) {
  return TAG_LABELS[tag] || titleCase(tag);
}

function worstSeverity(list) {
  return list.reduce((worst, f) => (SEVERITY_RANK[f.severity] || 0) > (SEVERITY_RANK[worst] || 0) ? f.severity : worst, null);
}

const ICONS = {
  more: `<svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor" aria-hidden="true"><circle cx="5" cy="12" r="1.8"/><circle cx="12" cy="12" r="1.8"/><circle cx="19" cy="12" r="1.8"/></svg>`,
  grip: `<svg viewBox="0 0 10 16" width="8" height="14" fill="currentColor" aria-hidden="true"><circle cx="2.5" cy="3" r="1.4"/><circle cx="7.5" cy="3" r="1.4"/><circle cx="2.5" cy="8" r="1.4"/><circle cx="7.5" cy="8" r="1.4"/><circle cx="2.5" cy="13" r="1.4"/><circle cx="7.5" cy="13" r="1.4"/></svg>`,
  check: `<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M20 6 9 17l-5-5"/></svg>`,
  drop: `<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 4v12"/><path d="m6 10 6 6 6-6"/><path d="M4 20h16"/></svg>`,
  edit: `<svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg>`,
  remove: `<svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 6h18"/><path d="M8 6V4h8v2"/><path d="M19 6l-1 14H6L5 6"/></svg>`
};

/**
 * Small bag illustration whose interior fills up to the bag's volume percentage.
 */
function getBagSvg(bag) {
  const pct = Math.max(0, Math.min(bag.fillPercentage, 100));
  const clipId = `clip-${String(bag.id).replace(/[^a-zA-Z0-9_-]/g, "")}`;
  let body, extras;

  if (bag.category === "PERSONAL_ITEM") {
    body = { x: 8, y: 10, w: 30, h: 38, rx: 11 };
    extras = `
      <path d="M17 10V7a6 6 0 0 1 12 0v3" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"/>
      <rect x="14" y="31" width="18" height="11" rx="3" fill="none" stroke="currentColor" stroke-width="2"/>`;
  } else if (bag.category === "CARRY_ON") {
    body = { x: 9, y: 14, w: 28, h: 31, rx: 5 };
    extras = `
      <path d="M17 14V4h12v10" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linejoin="round"/>
      <circle cx="14" cy="49" r="2.5" fill="currentColor"/><circle cx="32" cy="49" r="2.5" fill="currentColor"/>`;
  } else {
    body = { x: 6, y: 11, w: 34, h: 35, rx: 5 };
    extras = `
      <path d="M16 11V5h14v6" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linejoin="round"/>
      <path d="M17 17v23M29 17v23" stroke="currentColor" stroke-width="2" stroke-linecap="round" opacity="0.5"/>
      <circle cx="11" cy="49" r="2.5" fill="currentColor"/><circle cx="35" cy="49" r="2.5" fill="currentColor"/>`;
  }

  const fillH = (body.h * pct) / 100;
  return `
    <svg viewBox="0 0 46 52" aria-hidden="true">
      <defs><clipPath id="${clipId}"><rect x="${body.x}" y="${body.y}" width="${body.w}" height="${body.h}" rx="${body.rx}"/></clipPath></defs>
      <rect x="${body.x}" y="${body.y}" width="${body.w}" height="${body.h}" rx="${body.rx}" fill="currentColor" opacity="0.1"/>
      <rect class="fill-${bag.capacityStatus}" clip-path="url(#${clipId})" x="${body.x}" y="${body.y + body.h - fillH}" width="${body.w}" height="${fillH}" opacity="0.85"/>
      <rect x="${body.x}" y="${body.y}" width="${body.w}" height="${body.h}" rx="${body.rx}" fill="none" stroke="currentColor" stroke-width="2.5"/>
      ${extras}
    </svg>
  `;
}

/* ================= ITEM ACTION MENU ================= */

let openMenu = null;

function closeMenu() {
  if (!openMenu) return;
  openMenu.anchor.setAttribute("aria-expanded", "false");
  openMenu.el.remove();
  openMenu = null;
}

function toggleItemMenu(anchor, item, currentContainerId) {
  if (openMenu && openMenu.anchor === anchor) {
    closeMenu();
    return;
  }
  closeMenu();

  const menu = document.createElement("div");
  menu.className = "item-menu";
  menu.setAttribute("role", "menu");

  const addButton = (label, onClick, extraClass = "", leading = "") => {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.setAttribute("role", "menuitem");
    btn.className = `menu-item ${extraClass}`;
    btn.innerHTML = `${leading}<span>${label}</span>`;
    btn.addEventListener("click", () => { closeMenu(); onClick(); });
    menu.appendChild(btn);
  };

  const heading = document.createElement("div");
  heading.className = "menu-label";
  heading.textContent = "Move to";
  menu.appendChild(heading);

  const destinations = [
    { id: "UNPACKED", category: "UNPACKED", label: "To pack" },
    ...appState.trip.luggageContainers.map(b => ({
      id: b.id,
      category: b.category,
      label: escapeHtml(b.name.replace(/\s*\(\d+L\)/, ""))
    }))
  ];
  destinations.forEach(dest => {
    if (dest.id === currentContainerId) return;
    addButton(dest.label, () => moveItem(item.id, dest.id), "", `<span class="dot to-${dest.category}" aria-hidden="true"></span>`);
  });

  menu.appendChild(Object.assign(document.createElement("div"), { className: "menu-sep" }));
  addButton("Edit weight &amp; size", () => editItem(item), "", ICONS.edit);
  addButton("Remove", () => removeItem(item.id), "danger", ICONS.remove);

  document.body.appendChild(menu);
  const r = anchor.getBoundingClientRect();
  const left = Math.max(8, Math.min(r.right - menu.offsetWidth, window.innerWidth - menu.offsetWidth - 8));
  let top = r.bottom + 4;
  if (top + menu.offsetHeight > window.innerHeight - 8) top = Math.max(8, r.top - menu.offsetHeight - 4);
  menu.style.left = `${left + window.scrollX}px`;
  menu.style.top = `${top + window.scrollY}px`;

  anchor.setAttribute("aria-expanded", "true");
  openMenu = { el: menu, anchor };
  const first = menu.querySelector(".menu-item");
  if (first) first.focus();
}

document.addEventListener("click", (e) => {
  if (openMenu && !openMenu.el.contains(e.target) && !openMenu.anchor.contains(e.target)) closeMenu();
});
document.addEventListener("keydown", (e) => {
  if (e.key === "Escape" && openMenu) {
    const anchor = openMenu.anchor;
    closeMenu();
    anchor.focus();
  }
});
window.addEventListener("resize", closeMenu);

/* ================= RENDERING ================= */

// Findings keyed by item id, refreshed on every render.
let findingsByItem = {};

function createItemCard(item, currentContainerId) {
  const card = document.createElement("div");
  card.className = "item-card";
  card.draggable = true;
  card.addEventListener("dragstart", (e) => {
    closeMenu();
    e.dataTransfer.setData("text/plain", item.id);
    e.dataTransfer.effectAllowed = "move";
    dragState = { item, sourceId: currentContainerId };
    document.body.classList.add("is-dragging");
    // Fade the original after the browser has captured the drag image.
    requestAnimationFrame(() => card.classList.add("dragging"));
  });
  card.addEventListener("dragend", endDrag);

  const liquidText = item.liquidMl > 0 ? ` · ${item.liquidMl} ml` : "";
  const batteryText = item.batteryMah > 0 ? ` · ${item.batteryMah.toLocaleString()} mAh` : "";
  const tagsHtml = (item.tags || [])
    .map(t => `<span class="tag ${t}">${escapeHtml(tagLabel(t))}</span>`).join("");

  const itemFindings = findingsByItem[item.id] || [];
  const worst = worstSeverity(itemFindings);
  if (worst) card.classList.add(`has-${worst}`);
  const issueHtml = worst
    ? `<span class="issue-mark ${worst}" tabindex="0" role="img" aria-label="${escapeHtml(SEVERITY_LABELS[worst])}: ${escapeHtml(itemFindings.map(f => f.message).join(" "))}" title="${escapeHtml(itemFindings.map(f => `${SEVERITY_LABELS[f.severity] || f.severity} – ${f.category}: ${f.message}`).join("\n"))}">${worst === "TIP" ? "i" : "!"}</span>`
    : "";

  card.innerHTML = `
    <span class="grip" aria-hidden="true">${ICONS.grip}</span>
    <span class="item-icon" aria-hidden="true">${getItemIcon(item)}</span>
    <div class="item-main">
      <span class="item-name" title="${escapeHtml(item.name)}">${escapeHtml(item.name)}</span>
      <div class="item-sub">
        <span class="item-specs">${item.weightKg.toFixed(2)} kg · ${item.volumeL.toFixed(1)} L${liquidText}${batteryText}</span>
        ${tagsHtml}
      </div>
    </div>
    ${issueHtml}
    <button type="button" class="icon-btn menu-btn" aria-haspopup="menu" aria-expanded="false" title="Move, edit or remove" aria-label="Actions for ${escapeHtml(item.name)}">${ICONS.more}</button>
  `;

  card.querySelector(".menu-btn").addEventListener("click", (e) => {
    e.stopPropagation();
    toggleItemMenu(e.currentTarget, item, currentContainerId);
  });

  return card;
}

function meterHtml(kind, label, valueHtml, pct, status, extraClass = "") {
  return `
    <div class="meter meter-${kind}">
      <div class="meter-label">
        <span class="meter-name">${label}</span>
        <span class="meter-value ${extraClass}">${valueHtml}</span>
      </div>
      <div class="progress-track">
        <div class="progress-fill ${status}" style="width:${pct}%"></div>
        <div class="progress-preview"></div>
      </div>
    </div>
  `;
}

function render() {
  const { trip, findings, advisory } = appState;
  closeMenu();
  dragState = null;
  document.body.classList.remove("is-dragging");

  document.body.dataset.season = trip.season;

  // Index findings by the item / bag they refer to.
  findingsByItem = {};
  const findingsByBag = {};
  findings.forEach(f => {
    if (f.itemId) (findingsByItem[f.itemId] = findingsByItem[f.itemId] || []).push(f);
    else if (f.bagId) (findingsByBag[f.bagId] = findingsByBag[f.bagId] || []).push(f);
  });

  document.getElementById("totalsBadge").textContent =
    `${trip.totalItemsWeightKg.toFixed(1)} kg · ${trip.totalItemsVolumeL.toFixed(1)} L`;

  const unpackedCount = trip.unpackedItems.length;
  document.getElementById("unpackedCount").textContent =
    unpackedCount === 0 ? "Everything is packed" : `${unpackedCount} item${unpackedCount === 1 ? "" : "s"} left`;

  const policy = trip.airlinePolicy;
  document.getElementById("airlineBanner").innerHTML = `
    <dl class="summary-facts">
      <div><dt>Destination</dt><dd>${escapeHtml(trip.destination.name)}</dd></div>
      <div><dt>Season</dt><dd>${escapeHtml(titleCase(trip.season))}</dd></div>
      <div><dt>Purpose</dt><dd>${escapeHtml(titleCase(trip.purpose))}</dd></div>
      <div><dt>Duration</dt><dd>${trip.durationDays} day${trip.durationDays === 1 ? "" : "s"}</dd></div>
      <div class="fact-policy"><dt>${escapeHtml(policy.tierName)}</dt><dd>${escapeHtml(policy.description)}</dd></div>
    </dl>
  `;

  const overBanner = document.getElementById("overAllowanceBanner");
  if (trip.aboveAllowedAmount) {
    overBanner.classList.remove("hidden");
    overBanner.textContent = `Warning: You are carrying above the normally allowed amount for ${policy.tierName} (${formatAllowanceShort(policy)}). Extra baggage fees may apply.`;
  } else {
    overBanner.classList.add("hidden");
  }

  // To pack column
  const unpackedZone = document.getElementById("unpackedDropZone");
  unpackedZone.innerHTML = "";
  if (unpackedCount === 0) {
    unpackedZone.innerHTML = `<div class="empty-drop">${ICONS.check}<span>All items are packed into your luggage!</span></div>`;
  } else {
    trip.unpackedItems.forEach(item => unpackedZone.appendChild(createItemCard(item, "UNPACKED")));
  }

  // Bag columns
  const bagsGrid = document.getElementById("bagsGrid");
  bagsGrid.innerHTML = "";
  trip.luggageContainers.forEach(bag => {
    const unit = document.createElement("section");
    unit.className = `column luggage-unit ${bag.category} ${bag.overflowing ? "overflow" : ""}`;
    unit.dataset.containerId = bag.id;
    unit._bag = bag;
    setupDropZone(unit);

    const volPct = Math.min(bag.fillPercentage, 100);
    const weightOver = bag.items.length > 0 && bag.totalWeightKg > bag.airlineWeightLimitKg;
    const weightPct = bag.airlineWeightLimitKg > 0
      ? Math.min((bag.totalWeightKg / bag.airlineWeightLimitKg) * 100, 100)
      : 0;
    const weightStatus = weightOver ? "OVERFLOW" : weightPct >= 85 && bag.items.length > 0 ? "TIGHT" : "SAFE";
    const overflowBadge = bag.overflowing ? `<div class="overflow-badge">Risk of Overflow!</div>` : "";

    const bagFindings = findingsByBag[bag.id] || [];
    const bagWorst = worstSeverity(bagFindings);
    const bagIssues = bagWorst
      ? `<span class="bag-issues ${bagWorst}" title="${escapeHtml(bagFindings.map(f => `${f.category}: ${f.message}`).join("\n"))}">${bagFindings.length} ${bagFindings.length === 1 ? "issue" : "issues"}</span>`
      : "";

    unit.innerHTML = `
      <div class="column-head">
        <div class="column-title">
          <span class="col-icon bag-figure">${getBagSvg(bag)}</span>
          <div class="column-heading">
            <h2>${escapeHtml(bag.name)}</h2>
            <p class="column-meta">${escapeHtml(bag.dimensions)} · ${bag.cabinBag ? "Cabin bag" : "Checked hold"}</p>
          </div>
          ${bagIssues}
          <button type="button" class="icon-btn remove-bag-btn" title="Remove this bag (packed items return to To pack)" aria-label="Remove ${escapeHtml(bag.name)}">${ICONS.remove}</button>
        </div>
        ${overflowBadge}
        <div class="meters">
          ${meterHtml("vol", "Volume", `<strong>${bag.usedVolumeL.toFixed(1)}</strong> / ${bag.maxCapacityL.toFixed(0)} L · ${bag.fillPercentage.toFixed(0)}%`, volPct, bag.capacityStatus)}
          ${meterHtml("wt", "Weight", `<strong>${bag.totalWeightKg.toFixed(1)}</strong> / ${bag.airlineWeightLimitKg.toFixed(0)} kg`, weightPct, weightStatus, weightOver ? "weight-over" : "")}
        </div>
        <div class="drop-forecast" aria-live="polite"></div>
      </div>
      <div class="luggage-cavity item-list"></div>
    `;

    unit.querySelector(".remove-bag-btn").addEventListener("click", () => removeBag(bag.id));
    const cavity = unit.querySelector(".luggage-cavity");
    if (bag.items.length === 0) {
      cavity.innerHTML = `<div class="empty-drop">${ICONS.drop}<span>Drag items here</span></div>`;
    } else {
      bag.items.forEach(item => cavity.appendChild(createItemCard(item, bag.id)));
    }
    bagsGrid.appendChild(unit);
  });

  // Recommended luggage
  const featurePills = (advisory.recommendedFeatures || [])
    .map(f => `<span class="tag">${escapeHtml(f)}</span>`).join("");
  document.getElementById("advisoryBox").innerHTML = `
    <div class="rec-type">${escapeHtml(advisory.recommendedBagType)}</div>
    ${featurePills ? `<div class="feature-pills">${featurePills}</div>` : ""}
  `;

  // Status pills in the summary bar
  const count = sev => findings.filter(f => f.severity === sev).length;
  const blocking = count("PROHIBITED") + count("ERROR");
  const warnings = count("WARNING");
  const tips = count("TIP");
  const plural = (n, word) => `${n} ${word}${n === 1 ? "" : "s"}`;
  const pills = [];
  if (blocking) pills.push(`<span class="status-pill bad">${plural(blocking, "issue")}</span>`);
  if (warnings) pills.push(`<span class="status-pill warn">${plural(warnings, "warning")}</span>`);
  if (tips) pills.push(`<span class="status-pill info">${plural(tips, "reminder")}</span>`);
  if (!pills.length) pills.push(`<span class="status-pill ok">${ICONS.check} All checks pass</span>`);
  document.getElementById("checksSummary").innerHTML = pills.join("");

  // Compliance findings, most severe first
  const findingsEl = document.getElementById("findingsList");
  if (findings.length === 0) {
    findingsEl.innerHTML = `<div class="finding-ok">${ICONS.check}<span>All packed bags pass current airline, security, and customs checks!</span></div>`;
  } else {
    const sorted = [...findings].sort((a, b) => (SEVERITY_RANK[b.severity] || 0) - (SEVERITY_RANK[a.severity] || 0));
    findingsEl.innerHTML = sorted.map(f => `
      <div class="finding ${f.severity}">
        <div class="finding-head">
          <span class="sev">${escapeHtml(SEVERITY_LABELS[f.severity] || f.severity)}</span>
          <span class="finding-cat">${escapeHtml(f.category)}</span>
        </div>
        <div>${escapeHtml(f.message)}</div>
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
