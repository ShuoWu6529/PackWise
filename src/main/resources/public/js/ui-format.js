/**
 * UiFormat — stateless formatting helpers shared by the GUI classes:
 * labels, icons, HTML escaping and the bag illustration.
 */
export class UiFormat {
  static TAG_LABELS = {
    LIQUID: "Liquid",
    LITHIUM_BATTERY: "Li-ion",
    PROHIBITED_FOOD: "Meat / produce",
    FRAGILE: "Fragile",
    ESSENTIAL: "Essential"
  };

  static SEVERITY_LABELS = {
    PROHIBITED: "Prohibited",
    ERROR: "Error",
    WARNING: "Warning",
    TIP: "Tip"
  };

  static SEVERITY_RANK = { PROHIBITED: 4, ERROR: 3, WARNING: 2, TIP: 1 };

  static ICONS = {
    more: `<svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor" aria-hidden="true"><circle cx="5" cy="12" r="1.8"/><circle cx="12" cy="12" r="1.8"/><circle cx="19" cy="12" r="1.8"/></svg>`,
    grip: `<svg viewBox="0 0 10 16" width="8" height="14" fill="currentColor" aria-hidden="true"><circle cx="2.5" cy="3" r="1.4"/><circle cx="7.5" cy="3" r="1.4"/><circle cx="2.5" cy="8" r="1.4"/><circle cx="7.5" cy="8" r="1.4"/><circle cx="2.5" cy="13" r="1.4"/><circle cx="7.5" cy="13" r="1.4"/></svg>`,
    check: `<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M20 6 9 17l-5-5"/></svg>`,
    drop: `<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 4v12"/><path d="m6 10 6 6 6-6"/><path d="M4 20h16"/></svg>`,
    edit: `<svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg>`,
    remove: `<svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 6h18"/><path d="M8 6V4h8v2"/><path d="M19 6l-1 14H6L5 6"/></svg>`
  };

  /** "1 Personal + 1 Carry-On + 2 Checked" for an airline tier. */
  static allowanceSummary(policy) {
    const parts = [];
    const add = (allowance, label) => {
      if (allowance && allowance.maxCount > 0) parts.push(`${allowance.maxCount} ${label}`);
    };
    add(policy.personalItemAllowance, "Personal");
    add(policy.carryOnAllowance, "Carry-On");
    add(policy.checkedBagAllowance, "Checked");
    return parts.join(" + ");
  }

  /** Bag name without its size label, e.g. "Carry-On Spinner #2". */
  static shortBagName(bag) {
    return bag.name.replace(/\s*\(\d+L\)/, "");
  }

  static titleCase(str) {
    return String(str).toLowerCase().replace(/_/g, " ").replace(/\b\w/g, c => c.toUpperCase());
  }

  static escapeHtml(str) {
    return String(str).replace(/[&<>"']/g, s => ({
      "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;"
    }[s]));
  }

  static tagLabel(tag) {
    return UiFormat.TAG_LABELS[tag] || UiFormat.titleCase(tag);
  }

  static severityLabel(severity) {
    return UiFormat.SEVERITY_LABELS[severity] || severity;
  }

  static worstSeverity(findings) {
    const rank = UiFormat.SEVERITY_RANK;
    return findings.reduce((worst, f) => (rank[f.severity] || 0) > (rank[worst] || 0) ? f.severity : worst, null);
  }

  /** Same thresholds as Luggage.getCapacityStatus() on the server. */
  static capacityStatus(pct) {
    if (pct > 100) return "OVERFLOW";
    if (pct >= 85) return "TIGHT";
    return "SAFE";
  }

  static itemIcon(item) {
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

  /** Small bag illustration whose interior fills up to the bag's volume percentage. */
  static bagSvg(bag) {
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
}
