# PackWise — Use Case Diagram & Formal Descriptions

![PackWise Use Case Diagram](images/use-case-diagram.svg)

---

## Primary Actor
* **Traveler:** End user planning a trip, organizing belongings into luggage containers, and checking compliance before flying.

---

## Use Case Descriptions

### UC1: Configure Trip & Generate Starter Packing List
* **Actor:** Traveler
* **Preconditions:** The PackWise application is running locally and JSON catalogs (`destinations.json`, `items.json`) are loaded.
* **Main Flow:**
  1. Traveler selects a destination (`JP`, `AU`, `UK`, or `US`), season, trip purpose (`BUSINESS`, `LEISURE`, or `OUTDOOR`), duration in days (`1–60`), and airline tier (`BUDGET`, `STANDARD`, or `PREMIUM`).
  2. Traveler submits the trip configuration.
  3. System instantiates the corresponding `AirlinePolicy` via `AirlinePolicyFactory` and initializes three preset `Luggage` containers (`PersonalItem`, `CarryOn`, `CheckedBag`).
  4. System selects the matching `PackingStrategy` and generates a starter list of `PackableItem` objects scaled by trip duration.
  5. System notifies all `TripObserver` instances (`CapacityObserver`, `ComplianceObserver`, `TipsEngine`) and renders the starter list, luggage containers, and initial tips.
* **Alternate / Exception Flow:**
  * *Invalid duration or unknown destination/tier:* System returns HTTP 400 and displays an error toast without corrupting current state.
* **Postconditions:** A new `Trip` is active with a populated unpacked starter list and fresh advisory tips.

---

### UC2: Customize Packing List & Item Sizing
* **Actor:** Traveler
* **Preconditions:** An active `Trip` exists.
* **Main Flow (Add Item):**
  1. Traveler enters item name, weight (kg), volume (L), optional liquid volume (ml), and regulatory tags (`LIQUID`, `LITHIUM_BATTERY`, `PROHIBITED_FOOD`, `FRAGILE`).
  2. System creates a new `PackableItem`, adds it to the unpacked list, notifies observers, and refreshes the UI.
* **Main Flow (Edit Item Size):**
  1. Traveler clicks **Edit Size** on an item and enters updated weight (kg), volume (L), and optional liquid volume (ml).
  2. System updates the `PackableItem`, notifies observers, and recalculates bag fill percentages, weights, and compliance rules.
* **Main Flow (Remove Item):**
  1. Traveler clicks **✕** on an item; system removes it from its current container and refreshes all observers.
* **Alternate / Exception Flow:**
  * *Negative weight/volume or blank name:* `PackableItem` rejects the input (`IllegalArgumentException`) and the UI shows an error notification.
* **Postconditions:** Packing list and all dependent capacity/compliance metrics reflect the updated items.

---

### UC3: Pack & Move Items Across Luggage Containers
* **Actor:** Traveler
* **Preconditions:** An active `Trip` exists with at least one `PackableItem`.
* **Main Flow:**
  1. Traveler drags an item into a target luggage graphic (`PersonalItem`, `CarryOn`, `CheckedBag`, or back to `UNPACKED`) or clicks a quick-move button.
  2. `TripSession.moveItem()` removes the item from its source container and appends it to the target container.
  3. `CapacityObserver` recalculates fill percentage (`SAFE < 85%`, `TIGHT 85–100%`, `OVERFLOW > 100%`).
  4. `ComplianceObserver` and `TipsEngine` re-evaluate all rules.
  5. UI updates the rising interior fill level, turning red with a **"Risk of Overflow!"** alert if capacity exceeds 100%.
* **Postconditions:** Item resides in the target container and all visual fill bars and alerts are synchronized.

---

### UC4: Review Compliance Findings & Luggage Advisory
* **Actor:** Traveler
* **Preconditions:** An active `Trip` exists (automatically triggered after UC1, UC2, or UC3).
* **Main Flow:**
  1. `ComplianceObserver` runs `AirlineLimitRule`, `SecurityRule`, and `CustomsProhibitionRule`.
  2. `TipsEngine` calculates the recommended luggage category (`PersonalItem`, `CarryOn`, or `CheckedBag`), minimum volume, recommended features (e.g., *Waterproof*, *Hard-Shell*), and destination tips.
  3. UI displays color-coded findings (`PROHIBITED`, `ERROR`, `WARNING`, `TIP`) alongside the dynamic Tips list.
* **Postconditions:** Traveler has actionable feedback to resolve overflow, weight, security, or customs violations before travel.
