/**
 * ItemMenu — the small pop-up menu opened from an item card's "⋯" button.
 * It only knows how to show a list of entries next to an anchor and run the chosen action.
 *
 * Entry shapes:
 *   { type: "label", text }
 *   { type: "separator" }
 *   { type: "action", label, onSelect, className?, leadingHtml? }
 */
export class ItemMenu {
  #menuEl = null;
  #anchor = null;

  constructor() {
    document.addEventListener("click", (e) => {
      if (this.#menuEl && !this.#menuEl.contains(e.target) && !this.#anchor.contains(e.target)) this.close();
    });
    document.addEventListener("keydown", (e) => {
      if (e.key === "Escape" && this.#menuEl) {
        const anchor = this.#anchor;
        this.close();
        anchor.focus();
      }
    });
    window.addEventListener("resize", () => this.close());
  }

  toggle(anchor, entries) {
    if (this.#menuEl && this.#anchor === anchor) {
      this.close();
      return;
    }
    this.close();

    const menu = document.createElement("div");
    menu.className = "item-menu";
    menu.setAttribute("role", "menu");
    entries.forEach(entry => menu.appendChild(this.#createEntry(entry)));
    document.body.appendChild(menu);
    this.#position(menu, anchor);

    anchor.setAttribute("aria-expanded", "true");
    this.#menuEl = menu;
    this.#anchor = anchor;
    const first = menu.querySelector(".menu-item");
    if (first) first.focus();
  }

  close() {
    if (!this.#menuEl) return;
    this.#anchor.setAttribute("aria-expanded", "false");
    this.#menuEl.remove();
    this.#menuEl = null;
    this.#anchor = null;
  }

  #createEntry(entry) {
    if (entry.type === "label") {
      const label = document.createElement("div");
      label.className = "menu-label";
      label.textContent = entry.text;
      return label;
    }
    if (entry.type === "separator") {
      const sep = document.createElement("div");
      sep.className = "menu-sep";
      return sep;
    }
    const btn = document.createElement("button");
    btn.type = "button";
    btn.setAttribute("role", "menuitem");
    btn.className = `menu-item ${entry.className || ""}`;
    btn.innerHTML = `${entry.leadingHtml || ""}<span>${entry.label}</span>`;
    btn.addEventListener("click", () => {
      this.close();
      entry.onSelect();
    });
    return btn;
  }

  #position(menu, anchor) {
    const r = anchor.getBoundingClientRect();
    const left = Math.max(8, Math.min(r.right - menu.offsetWidth, window.innerWidth - menu.offsetWidth - 8));
    let top = r.bottom + 4;
    if (top + menu.offsetHeight > window.innerHeight - 8) top = Math.max(8, r.top - menu.offsetHeight - 4);
    menu.style.left = `${left + window.scrollX}px`;
    menu.style.top = `${top + window.scrollY}px`;
  }
}
