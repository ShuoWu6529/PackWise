import { ItemMenu } from "./item-menu.js";
import { UiFormat } from "./ui-format.js";

/**
 * PackWiseGUI — the PackWise webpage as an object (boundary object).
 *
 * Its private fields are the page components (forms, selects, panels), like the
 * attributes of a GUI class in a class diagram. Each public method is one use case the
 * Traveler can start; it asks the server through ApiClient and redraws the page with
 * the state that comes back.
 */
export class PackWiseGUI {
  static UNPACKED_ID = "UNPACKED";
  static TOAST_MS = 3200;

  // ---- Page components ----
  #tripForm;
  #destinationSelect;
  #seasonSelect;
  #purposeSelect;
  #durationInput;
  #airlineSelect;
  #addItemForm;
  #itemTypeSelect;
  #itemNameInput;
  #itemWeightInput;
  #itemVolumeInput;
  #itemLiquidMlInput;
  #liquidField;
  #itemBatteryMahInput;
  #batteryField;
  #itemFragileInput;
  #addBagButtons;
  #overAllowanceBanner;
  #airlineBanner;
  #checksSummary;
  #totalsBadge;
  #unpackedCount;
  #unpackedDropZone;
  #bagsGrid;
  #findingsList;
  #advisoryBox;
  #tipsList;
  #toast;

  // ---- Collaborators and view state ----
  #api;
  #itemMenu;
  #state = null;
  #bagsById = new Map();
  #findingsByItem = {};
  #dragState = null;
  #toastTimer = null;

  constructor(api) {
    this.#api = api;
    this.#itemMenu = new ItemMenu();

    this.#tripForm = document.getElementById("tripForm");
    this.#destinationSelect = document.getElementById("destinationSelect");
    this.#seasonSelect = document.getElementById("seasonSelect");
    this.#purposeSelect = document.getElementById("purposeSelect");
    this.#durationInput = document.getElementById("durationInput");
    this.#airlineSelect = document.getElementById("airlineSelect");
    this.#addItemForm = document.getElementById("addItemForm");
    this.#itemTypeSelect = document.getElementById("itemTypeSelect");
    this.#itemNameInput = document.getElementById("itemName");
    this.#itemWeightInput = document.getElementById("itemWeight");
    this.#itemVolumeInput = document.getElementById("itemVolume");
    this.#itemLiquidMlInput = document.getElementById("itemLiquidMl");
    this.#liquidField = document.getElementById("liquidField");
    this.#itemBatteryMahInput = document.getElementById("itemBatteryMah");
    this.#batteryField = document.getElementById("batteryField");
    this.#itemFragileInput = document.getElementById("itemFragile");
    this.#addBagButtons = document.querySelectorAll("[data-add-bag]");
    this.#overAllowanceBanner = document.getElementById("overAllowanceBanner");
    this.#airlineBanner = document.getElementById("airlineBanner");
    this.#checksSummary = document.getElementById("checksSummary");
    this.#totalsBadge = document.getElementById("totalsBadge");
    this.#unpackedCount = document.getElementById("unpackedCount");
    this.#unpackedDropZone = document.getElementById("unpackedDropZone");
    this.#bagsGrid = document.getElementById("bagsGrid");
    this.#findingsList = document.getElementById("findingsList");
    this.#advisoryBox = document.getElementById("advisoryBox");
    this.#tipsList = document.getElementById("tipsList");
    this.#toast = document.getElementById("toast");
  }

  /** Opens the page: fills the form options, then shows the current trip and its checks. */
  async start() {
    this.#wireEvents();
    try {
      await this.#loadCatalog();
    } catch (err) {
      this.#showToast(err.message);
      return;
    }
    if (await this.viewComplianceAndTips()) {
      this.#syncTripForm(this.#state.trip);
    }
  }

  // ======================= Use cases =======================

  /** UC-01 Configure Trip */
  configureTrip(destCode, season, purpose, days, tier) {
    return this.#applyServerState(this.#api.createTrip({
      destinationCode: destCode,
      season,
      purpose,
      durationDays: days,
      airlineTier: tier
    }));
  }

  /** UC-02 Add Item (itemType: GENERAL, LIQUID, BATTERY or FOOD) */
  addItem(itemType, name, weightKg, volumeL, liquidMl, batteryMah, tags) {
    return this.#applyServerState(this.#api.addItem({
      itemType,
      name,
      category: itemType === "GENERAL" ? "Custom" : UiFormat.titleCase(itemType),
      weightKg,
      volumeL,
      liquidMl,
      batteryMah,
      tags,
      targetBagId: PackWiseGUI.UNPACKED_ID
    }));
  }

  /** UC-03 Edit Item Size (liquidMl / batteryMah: null keeps the current value) */
  editItemSize(itemId, weightKg, volumeL, liquidMl, batteryMah) {
    return this.#applyServerState(this.#api.updateItem(itemId, { weightKg, volumeL, liquidMl, batteryMah }));
  }

  /** UC-04 Remove Item */
  removeItem(itemId) {
    return this.#applyServerState(this.#api.deleteItem(itemId));
  }

  /** UC-05 Move Item */
  moveItem(itemId, targetContainerId) {
    return this.#applyServerState(this.#api.moveItem(itemId, { targetContainerId }));
  }

  /** UC-06 View Compliance & Tips */
  viewComplianceAndTips() {
    return this.#applyServerState(this.#api.getState());
  }

  /** UC-07 Add Extra Luggage (category: PERSONAL_ITEM, CARRY_ON or CHECKED_BAG) */
  addExtraLuggage(category) {
    return this.#applyServerState(this.#api.addLuggage({ category }));
  }

  /** UC-08 Remove Luggage (its items go back to "To pack") */
  removeLuggage(bagId) {
    return this.#applyServerState(this.#api.deleteLuggage(bagId));
  }

  // ======================= Setup =======================

  async #loadCatalog() {
    const catalog = await this.#api.getCatalog();
    this.#populateSelect(this.#destinationSelect, catalog.destinations.map(d => ({ value: d.code, label: d.name })));
    this.#populateSelect(this.#seasonSelect, catalog.seasons.map(s => ({ value: s, label: UiFormat.titleCase(s) })));
    this.#populateSelect(this.#purposeSelect, catalog.purposes.map(p => ({ value: p, label: UiFormat.titleCase(p) })));
    this.#populateSelect(this.#airlineSelect, catalog.airlineTiers.map(a => ({
      value: a.tierCode,
      label: `${a.tierName} (${UiFormat.allowanceSummary(a)})`
    })));
  }

  #populateSelect(select, options) {
    select.innerHTML = options
      .map(o => `<option value="${UiFormat.escapeHtml(o.value)}">${UiFormat.escapeHtml(o.label)}</option>`)
      .join("");
  }

  #syncTripForm(trip) {
    this.#destinationSelect.value = trip.destination.code;
    this.#seasonSelect.value = trip.season;
    this.#purposeSelect.value = trip.purpose;
    this.#durationInput.value = trip.durationDays;
    this.#airlineSelect.value = trip.airlinePolicy.tierCode;
  }

  #wireEvents() {
    this.#tripForm.addEventListener("submit", (e) => {
      e.preventDefault();
      this.configureTrip(
        this.#destinationSelect.value,
        this.#seasonSelect.value,
        this.#purposeSelect.value,
        parseInt(this.#durationInput.value, 10) || 5,
        this.#airlineSelect.value
      );
    });

    this.#itemTypeSelect.addEventListener("change", () => this.#syncItemTypeFields());
    this.#syncItemTypeFields();

    this.#addItemForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      const itemType = this.#itemTypeSelect.value;
      const added = await this.addItem(
        itemType,
        this.#itemNameInput.value,
        parseFloat(this.#itemWeightInput.value) || 0,
        parseFloat(this.#itemVolumeInput.value) || 0,
        itemType === "LIQUID" ? (parseInt(this.#itemLiquidMlInput.value, 10) || 0) : 0,
        itemType === "BATTERY" ? (parseInt(this.#itemBatteryMahInput.value, 10) || 0) : 0,
        this.#itemFragileInput.checked ? ["FRAGILE"] : []
      );
      if (added) this.#resetAddItemForm();
    });

    this.#addBagButtons.forEach(btn =>
      btn.addEventListener("click", () => this.addExtraLuggage(btn.dataset.addBag)));

    this.#checksSummary.addEventListener("click", () => this.viewComplianceAndTips());
    this.#setupDropZone(this.#unpackedDropZone);
  }

  #resetAddItemForm() {
    this.#addItemForm.reset();
    this.#itemWeightInput.value = "0.5";
    this.#itemVolumeInput.value = "1.0";
    this.#itemLiquidMlInput.value = "150";
    this.#itemBatteryMahInput.value = "20000";
    this.#syncItemTypeFields();
  }

  /** Shows only the fields that matter for the chosen item type. */
  #syncItemTypeFields() {
    const type = this.#itemTypeSelect.value;
    this.#liquidField.classList.toggle("hidden", type !== "LIQUID");
    this.#batteryField.classList.toggle("hidden", type !== "BATTERY");
    const placeholders = {
      GENERAL: "e.g. Winter Coat, Sneakers",
      LIQUID: "e.g. Cologne 150ml, Shampoo",
      BATTERY: "e.g. Power Bank, Spare Battery",
      FOOD: "e.g. Beef Jerky, Fresh Fruit"
    };
    this.#itemNameInput.placeholder = placeholders[type] || "Item name";
  }

  /**
   * Waits for a server response, stores the new state and redraws the page.
   * Returns true on success; on failure shows the error and keeps the current page.
   */
  async #applyServerState(request) {
    try {
      this.#state = await request;
      this.#render();
      return true;
    } catch (err) {
      this.#showToast(err.message);
      return false;
    }
  }

  #showToast(msg) {
    this.#toast.textContent = msg;
    this.#toast.classList.remove("hidden");
    clearTimeout(this.#toastTimer);
    this.#toastTimer = setTimeout(() => this.#toast.classList.add("hidden"), PackWiseGUI.TOAST_MS);
  }

  // ======================= Item actions =======================

  #openItemMenu(anchor, item, currentContainerId) {
    const targets = [
      { id: PackWiseGUI.UNPACKED_ID, category: PackWiseGUI.UNPACKED_ID, label: "To pack" },
      ...this.#state.trip.luggageContainers.map(b => ({
        id: b.id,
        category: b.category,
        label: UiFormat.escapeHtml(UiFormat.shortBagName(b))
      }))
    ];

    const entries = [{ type: "label", text: "Move to" }];
    targets
      .filter(target => target.id !== currentContainerId)
      .forEach(target => entries.push({
        type: "action",
        label: target.label,
        leadingHtml: `<span class="dot to-${target.category}" aria-hidden="true"></span>`,
        onSelect: () => this.moveItem(item.id, target.id)
      }));
    entries.push({ type: "separator" });
    entries.push({
      type: "action",
      label: "Edit weight &amp; size",
      leadingHtml: UiFormat.ICONS.edit,
      onSelect: () => this.#promptItemSize(item)
    });
    entries.push({
      type: "action",
      label: "Remove",
      className: "danger",
      leadingHtml: UiFormat.ICONS.remove,
      onSelect: () => this.removeItem(item.id)
    });

    this.#itemMenu.toggle(anchor, entries);
  }

  /** Asks for the new size of an item, then runs the Edit Item Size use case. */
  #promptItemSize(item) {
    const weightText = prompt(`Edit weight (kg) for "${item.name}":`, item.weightKg);
    if (weightText === null) return;
    const volumeText = prompt(`Edit volume (L) for "${item.name}":`, item.volumeL);
    if (volumeText === null) return;

    let liquidMl = item.liquidMl;
    if (item.itemType === "LIQUID" || item.liquidMl > 0) {
      const liquidText = prompt(`Edit liquid volume (ml) for "${item.name}":`, item.liquidMl);
      if (liquidText !== null) liquidMl = parseInt(liquidText, 10) || 0;
    }

    let batteryMah = null;
    if (item.itemType === "BATTERY" || item.batteryMah > 0) {
      batteryMah = item.batteryMah;
      const mahText = prompt(`Edit battery capacity (mAh) for "${item.name}" (max 27,000 mAh):`, item.batteryMah || 20000);
      if (mahText !== null) batteryMah = parseInt(mahText, 10) || 0;
    }

    const weightKg = parseFloat(weightText);
    const volumeL = parseFloat(volumeText);
    if (Number.isNaN(weightKg) || Number.isNaN(volumeL)) {
      this.#showToast("Please enter numbers for weight and volume.");
      return;
    }
    this.editItemSize(item.id, weightKg, volumeL, liquidMl, batteryMah);
  }

  // ======================= Drag & drop =======================

  #setupDropZone(zone) {
    zone.addEventListener("dragover", (e) => {
      e.preventDefault();
      if (e.dataTransfer) e.dataTransfer.dropEffect = "move";
      zone.classList.add("drag-over");
      if (!zone.dataset.previewing) {
        zone.dataset.previewing = "1";
        this.#showDropPreview(zone);
      }
    });
    zone.addEventListener("dragleave", (e) => {
      if (!zone.contains(e.relatedTarget)) {
        zone.classList.remove("drag-over");
        this.#clearDropPreview(zone);
      }
    });
    zone.addEventListener("drop", (e) => {
      e.preventDefault();
      zone.classList.remove("drag-over");
      this.#clearDropPreview(zone);
      const itemId = e.dataTransfer.getData("text/plain");
      const targetId = zone.dataset.containerId;
      // Dropping back where it came from changes nothing.
      if (this.#dragState && this.#dragState.item.id === itemId && this.#dragState.sourceId === targetId) return;
      if (itemId && targetId) this.moveItem(itemId, targetId);
    });
  }

  /** While an item hovers over a bag, show where its volume and weight would land. */
  #showDropPreview(zone) {
    const bag = this.#bagsById.get(zone.dataset.containerId);
    if (!bag || !this.#dragState || this.#dragState.sourceId === bag.id) return;
    const item = this.#dragState.item;

    const volNow = Math.min(bag.fillPercentage, 100);
    const volAfterRaw = ((bag.usedVolumeL + item.volumeL) / bag.maxCapacityL) * 100;
    const volAfter = Math.min(volAfterRaw, 100);
    const volStatus = UiFormat.capacityStatus(volAfterRaw);

    const limit = bag.airlineWeightLimitKg;
    const wtAfterKg = bag.totalWeightKg + item.weightKg;
    const wtNow = limit > 0 ? Math.min((bag.totalWeightKg / limit) * 100, 100) : 0;
    const wtAfter = limit > 0 ? Math.min((wtAfterKg / limit) * 100, 100) : 0;
    const wtStatus = limit > 0 && wtAfterKg > limit ? "OVERFLOW" : wtAfter >= 85 ? "TIGHT" : "SAFE";

    const setPreview = (selector, from, to, status) => {
      const el = zone.querySelector(selector);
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

  #clearDropPreview(zone) {
    delete zone.dataset.previewing;
    zone.querySelectorAll(".progress-preview").forEach(el => { el.style.width = "0"; });
    const forecast = zone.querySelector(".drop-forecast");
    if (forecast) forecast.className = "drop-forecast";
  }

  #endDrag() {
    this.#dragState = null;
    document.body.classList.remove("is-dragging");
    document.querySelectorAll(".item-card.dragging").forEach(el => el.classList.remove("dragging"));
    document.querySelectorAll(".drag-over").forEach(el => el.classList.remove("drag-over"));
    document.querySelectorAll("[data-previewing]").forEach(zone => this.#clearDropPreview(zone));
  }

  // ======================= Rendering =======================

  #render() {
    const { trip, findings, advisory } = this.#state;
    this.#itemMenu.close();
    this.#dragState = null;
    document.body.classList.remove("is-dragging");
    document.body.dataset.season = trip.season;

    // Index findings by the item / bag they refer to.
    this.#findingsByItem = {};
    const findingsByBag = {};
    findings.forEach(f => {
      if (f.itemId) (this.#findingsByItem[f.itemId] = this.#findingsByItem[f.itemId] || []).push(f);
      else if (f.bagId) (findingsByBag[f.bagId] = findingsByBag[f.bagId] || []).push(f);
    });

    this.#renderSummary(trip);
    this.#renderUnpacked(trip);
    this.#renderBags(trip, findingsByBag);
    this.#renderAdvisory(advisory);
    this.#renderChecks(findings);
  }

  #renderSummary(trip) {
    const esc = UiFormat.escapeHtml;
    this.#totalsBadge.textContent =
      `${trip.totalItemsWeightKg.toFixed(1)} kg · ${trip.totalItemsVolumeL.toFixed(1)} L`;

    const policy = trip.airlinePolicy;
    this.#airlineBanner.innerHTML = `
      <dl class="summary-facts">
        <div><dt>Destination</dt><dd>${esc(trip.destination.name)}</dd></div>
        <div><dt>Season</dt><dd>${esc(UiFormat.titleCase(trip.season))}</dd></div>
        <div><dt>Purpose</dt><dd>${esc(UiFormat.titleCase(trip.purpose))}</dd></div>
        <div><dt>Duration</dt><dd>${trip.durationDays} day${trip.durationDays === 1 ? "" : "s"}</dd></div>
        <div class="fact-policy"><dt>${esc(policy.tierName)}</dt><dd>${esc(policy.description)}</dd></div>
      </dl>
    `;

    this.#overAllowanceBanner.classList.toggle("hidden", !trip.aboveAllowedAmount);
    this.#overAllowanceBanner.textContent = trip.aboveAllowedAmount
      ? `Warning: You are carrying above the normally allowed amount for ${policy.tierName} (${UiFormat.allowanceSummary(policy)}). Extra baggage fees may apply.`
      : "";
  }

  #renderUnpacked(trip) {
    const count = trip.unpackedItems.length;
    this.#unpackedCount.textContent =
      count === 0 ? "Everything is packed" : `${count} item${count === 1 ? "" : "s"} left`;

    this.#unpackedDropZone.innerHTML = "";
    if (count === 0) {
      this.#unpackedDropZone.innerHTML =
        `<div class="empty-drop">${UiFormat.ICONS.check}<span>All items are packed into your luggage!</span></div>`;
    } else {
      trip.unpackedItems.forEach(item =>
        this.#unpackedDropZone.appendChild(this.#createItemCard(item, PackWiseGUI.UNPACKED_ID)));
    }
  }

  #renderBags(trip, findingsByBag) {
    this.#bagsById = new Map(trip.luggageContainers.map(bag => [bag.id, bag]));
    this.#bagsGrid.innerHTML = "";
    trip.luggageContainers.forEach(bag =>
      this.#bagsGrid.appendChild(this.#createBagColumn(bag, findingsByBag[bag.id] || [])));
  }

  #createBagColumn(bag, bagFindings) {
    const esc = UiFormat.escapeHtml;
    const unit = document.createElement("section");
    unit.className = `column luggage-unit ${bag.category} ${bag.overflowing ? "overflow" : ""}`;
    unit.dataset.containerId = bag.id;
    this.#setupDropZone(unit);

    const volPct = Math.min(bag.fillPercentage, 100);
    const weightOver = bag.items.length > 0 && bag.totalWeightKg > bag.airlineWeightLimitKg;
    const weightPct = bag.airlineWeightLimitKg > 0
      ? Math.min((bag.totalWeightKg / bag.airlineWeightLimitKg) * 100, 100)
      : 0;
    const weightStatus = weightOver ? "OVERFLOW" : weightPct >= 85 && bag.items.length > 0 ? "TIGHT" : "SAFE";
    const overflowBadge = bag.overflowing ? `<div class="overflow-badge">Risk of Overflow!</div>` : "";

    const bagWorst = UiFormat.worstSeverity(bagFindings);
    const bagIssues = bagWorst
      ? `<span class="bag-issues ${bagWorst}" title="${esc(bagFindings.map(f => `${f.category}: ${f.message}`).join("\n"))}">${bagFindings.length} ${bagFindings.length === 1 ? "issue" : "issues"}</span>`
      : "";

    unit.innerHTML = `
      <div class="column-head">
        <div class="column-title">
          <span class="col-icon bag-figure">${UiFormat.bagSvg(bag)}</span>
          <div class="column-heading">
            <h2>${esc(bag.name)}</h2>
            <p class="column-meta">${esc(bag.dimensions)} · ${bag.cabinBag ? "Cabin bag" : "Checked hold"}</p>
          </div>
          ${bagIssues}
          <button type="button" class="icon-btn remove-bag-btn" title="Remove this bag (packed items return to To pack)" aria-label="Remove ${esc(bag.name)}">${UiFormat.ICONS.remove}</button>
        </div>
        ${overflowBadge}
        <div class="meters">
          ${this.#meterHtml("vol", "Volume", `<strong>${bag.usedVolumeL.toFixed(1)}</strong> / ${bag.maxCapacityL.toFixed(0)} L · ${bag.fillPercentage.toFixed(0)}%`, volPct, bag.capacityStatus)}
          ${this.#meterHtml("wt", "Weight", `<strong>${bag.totalWeightKg.toFixed(1)}</strong> / ${bag.airlineWeightLimitKg.toFixed(0)} kg`, weightPct, weightStatus, weightOver ? "weight-over" : "")}
        </div>
        <div class="drop-forecast" aria-live="polite"></div>
      </div>
      <div class="luggage-cavity item-list"></div>
    `;

    unit.querySelector(".remove-bag-btn").addEventListener("click", () => this.removeLuggage(bag.id));
    const cavity = unit.querySelector(".luggage-cavity");
    if (bag.items.length === 0) {
      cavity.innerHTML = `<div class="empty-drop">${UiFormat.ICONS.drop}<span>Drag items here</span></div>`;
    } else {
      bag.items.forEach(item => cavity.appendChild(this.#createItemCard(item, bag.id)));
    }
    return unit;
  }

  #meterHtml(kind, label, valueHtml, pct, status, extraClass = "") {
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

  #createItemCard(item, currentContainerId) {
    const esc = UiFormat.escapeHtml;
    const card = document.createElement("div");
    card.className = "item-card";
    card.draggable = true;
    card.addEventListener("dragstart", (e) => {
      this.#itemMenu.close();
      e.dataTransfer.setData("text/plain", item.id);
      e.dataTransfer.effectAllowed = "move";
      this.#dragState = { item, sourceId: currentContainerId };
      document.body.classList.add("is-dragging");
      // Fade the original after the browser has captured the drag image.
      requestAnimationFrame(() => card.classList.add("dragging"));
    });
    card.addEventListener("dragend", () => this.#endDrag());

    const liquidText = item.liquidMl > 0 ? ` · ${item.liquidMl} ml` : "";
    const batteryText = item.batteryMah > 0 ? ` · ${item.batteryMah.toLocaleString()} mAh` : "";
    const tagsHtml = (item.tags || [])
      .map(t => `<span class="tag ${t}">${esc(UiFormat.tagLabel(t))}</span>`).join("");

    const itemFindings = this.#findingsByItem[item.id] || [];
    const worst = UiFormat.worstSeverity(itemFindings);
    if (worst) card.classList.add(`has-${worst}`);
    const issueHtml = worst
      ? `<span class="issue-mark ${worst}" tabindex="0" role="img" aria-label="${esc(UiFormat.severityLabel(worst))}: ${esc(itemFindings.map(f => f.message).join(" "))}" title="${esc(itemFindings.map(f => `${UiFormat.severityLabel(f.severity)} – ${f.category}: ${f.message}`).join("\n"))}">${worst === "TIP" ? "i" : "!"}</span>`
      : "";

    card.innerHTML = `
      <span class="grip" aria-hidden="true">${UiFormat.ICONS.grip}</span>
      <span class="item-icon" aria-hidden="true">${UiFormat.itemIcon(item)}</span>
      <div class="item-main">
        <span class="item-name" title="${esc(item.name)}">${esc(item.name)}</span>
        <div class="item-sub">
          <span class="item-specs">${item.weightKg.toFixed(2)} kg · ${item.volumeL.toFixed(1)} L${liquidText}${batteryText}</span>
          ${tagsHtml}
        </div>
      </div>
      ${issueHtml}
      <button type="button" class="icon-btn menu-btn" aria-haspopup="menu" aria-expanded="false" title="Move, edit or remove" aria-label="Actions for ${esc(item.name)}">${UiFormat.ICONS.more}</button>
    `;

    card.querySelector(".menu-btn").addEventListener("click", (e) => {
      e.stopPropagation();
      this.#openItemMenu(e.currentTarget, item, currentContainerId);
    });
    return card;
  }

  #renderAdvisory(advisory) {
    const esc = UiFormat.escapeHtml;
    const featurePills = (advisory.recommendedFeatures || [])
      .map(f => `<span class="tag">${esc(f)}</span>`).join("");
    this.#advisoryBox.innerHTML = `
      <div class="rec-type">${esc(advisory.recommendedBagType)}</div>
      ${featurePills ? `<div class="feature-pills">${featurePills}</div>` : ""}
    `;
    this.#tipsList.innerHTML = (advisory.tips || []).map(t => `<li>${esc(t)}</li>`).join("");
  }

  #renderChecks(findings) {
    const esc = UiFormat.escapeHtml;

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
    if (!pills.length) pills.push(`<span class="status-pill ok">${UiFormat.ICONS.check} All checks pass</span>`);
    this.#checksSummary.innerHTML = pills.join("");

    // Compliance findings, most severe first
    if (findings.length === 0) {
      this.#findingsList.innerHTML =
        `<div class="finding-ok">${UiFormat.ICONS.check}<span>All packed bags pass current airline, security, and customs checks!</span></div>`;
      return;
    }
    const rank = UiFormat.SEVERITY_RANK;
    const sorted = [...findings].sort((a, b) => (rank[b.severity] || 0) - (rank[a.severity] || 0));
    this.#findingsList.innerHTML = sorted.map(f => `
      <div class="finding ${f.severity}">
        <div class="finding-head">
          <span class="sev">${esc(UiFormat.severityLabel(f.severity))}</span>
          <span class="finding-cat">${esc(f.category)}</span>
        </div>
        <div>${esc(f.message)}</div>
      </div>
    `).join("");
  }
}
