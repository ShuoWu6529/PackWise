# PackWise — Project Specification Document

**Course:** Object-Oriented Programming (Final Project)  
**Submission Deadline:** December 10, 11:59 PM  
**Tech Stack:** Java 21 · Maven (`pom.xml` + `mvnw`/`mvnw.cmd`) · Javalin 6.4 · Jackson · JUnit 5 · Local HTML/CSS/JS GUI  
**Repository:** [PackWise](https://github.com/TirpitzS128/PackWise)

---

## 1. System Overview
**PackWise** is a self-contained, locally run Object-Oriented travel packing and compliance assistant. Users configure trip parameters, receive a context-aware starter packing list, interactively pack items into visual luggage containers (`PersonalItem`, `CarryOn`, `CheckedBag`), and receive real-time overflow alerts, luggage-type advice, airline-tier limit checks, aviation security warnings, and destination customs prohibitions.

All reference data is stored locally in JSON files under `src/main/resources/data/`—no external APIs or databases are used.

---

## 2. Implemented Core Features (In Scope)

### F1. Trip Configuration & Starter Packing List
* **Inputs:**
  * **Destination** (4 local country profiles in `destinations.json`: Japan `JP`, Australia `AU`, United Kingdom `UK`, United States `US`)
  * **Season** (`SPRING`, `SUMMER`, `FALL`, `WINTER`)
  * **Trip Purpose** (`BUSINESS`, `LEISURE`, `OUTDOOR`)
  * **Duration** (`1–60` days; daily clothing scales automatically up to 10×)
  * **Airline Tier** (`BUDGET`, `STANDARD`, `PREMIUM`)
* **Behavior:** Uses the **Strategy Pattern** (`BusinessPackingStrategy`, `LeisurePackingStrategy`, `OutdoorPackingStrategy`) to filter `items.json` and append purpose/weather-specific extras (e.g., compact umbrella for rainy leisure trips, first-aid kit for outdoor trips).

### F2. Custom Item Management & Manual Sizing
* Users can **add custom items** with name, weight (kg), volume (L), liquid volume (ml), and regulatory tags (`LIQUID`, `LITHIUM_BATTERY`, `PROHIBITED_FOOD`, `FRAGILE`, `ESSENTIAL`).
* Users can **edit** any item's weight, volume, and liquid ml manually (`Edit Size`) and **remove** any item from unpacked or packed containers.

### F3. Interactive Graphic Multi-Bag Packing Workspace
* Three preset illustrated luggage containers modeled via an abstract **`Luggage`** hierarchy:
  * **Personal Backpack (`PersonalItem`)** — 16 L · `40 × 30 × 15 cm` · 0.7 kg empty · Cabin bag
  * **Carry-On Spinner (`CarryOn`)** — 38 L · `55 × 38 × 23 cm` · 2.8 kg empty · Cabin bag
  * **Checked Suitcase (`CheckedBag`)** — 72 L · `75 × 48 × 30 cm` · 4.2 kg empty · Checked hold
* Items can be moved via **HTML5 drag-and-drop** or **quick-move buttons**.
* Each bag renders a rising interior fill bar with 3 states:
  * **Green (`SAFE`)**: `< 85%` capacity
  * **Amber (`TIGHT`)**: `85%–100%` capacity
  * **Red (`OVERFLOW`)**: `> 100%` capacity — shakes and displays a pulsing **"Risk of Overflow!"** badge.

### F4. Airline Tier, Security & Customs Compliance Engine
* Powered by the **Observer Pattern** (`TripSession` notifies `CapacityObserver`, `ComplianceObserver`, `LuggageRecommender`, and `TravelTipsGenerator` on every mutation) and polymorphic **`ComplianceRule`** implementations:
  * **`AirlineLimitRule`** (against `BudgetAirlinePolicy`, `StandardAirlinePolicy`, or `PremiumAirlinePolicy`): checks included bag counts, bag dimensions (`L × W × H`), and total packed weight (empty bag + items).
  * **`SecurityRule`**: flags liquids `> 100 ml` in cabin bags (`ERROR`) and lithium batteries packed in checked bags (`ERROR`), plus reminds users to pack unpacked lithium batteries in cabin bags (`TIP`).
  * **`CustomsProhibitionRule`**: flags destination-banned items (e.g., `PROHIBITED_FOOD` such as meat/produce entering Japan or Australia) as `PROHIBITED`.

### F5. Dynamic Tips & Luggage Type Advisor (`LuggageRecommender` + `TravelTipsGenerator`)
* Continuously recommends **what luggage type and capacity to look for** (e.g., *Carry-On (35L+)* vs. *Checked Suitcase (55L+)*) rather than commercial brands.
* Suggests key luggage traits with context (*Waterproof / Weather-Resistant*, *Hard-Shell / Padded Protection*, *4-Wheel Spinner*, *Backpack Straps*) and displays destination-specific travel and customs advisories.

### Explicitly Out of Scope
* Live airline APIs or web scraping
* Multi-airline fee calculators
* Automated bin-packing / auto-sort algorithms
* User accounts, authentication, or database servers

### Persistence
* The active trip (choices, items and which bag each item is in) is saved automatically to a local JSON file (`~/.packwise/trip.json`, or the path in `-Dpackwise.dataFile`) after every change and reopened on startup. An unreadable file is reported and the app starts on the example trip. No database is used.

---

## 3. OOP Architecture & Package Map

```text
src/main/java/com/packwise/
├── model/
│   ├── Dimensions.java            # Immutable LxWxH value object & fitsWithin()
│   ├── Season.java                # Enum: SPRING, SUMMER, FALL, WINTER
│   ├── TripPurpose.java           # Enum: BUSINESS, LEISURE, OUTDOOR (+ luggage feature, weather exposure)
│   ├── ItemTag.java               # Enum: LIQUID, LITHIUM_BATTERY, PROHIBITED_FOOD, FRAGILE, ESSENTIAL
│   ├── CapacityStatus.java        # Enum: SAFE, TIGHT, OVERFLOW
│   ├── PackableItem.java          # Encapsulated item with validated weight/volume/liquidMl
│   ├── ItemTemplate.java          # Catalog entry: matches(season, purpose) & toPackableItem(days)
│   ├── Destination.java           # Local country profile (weather + customs prohibitions)
│   ├── Luggage.java               # Abstract base class (volume, weight, fill %, overflow, getAllowance())
│   ├── PersonalItem.java          # Concrete Luggage subclass (cabin, 16L)
│   ├── CarryOn.java               # Concrete Luggage subclass (cabin, 38L)
│   ├── CheckedBag.java            # Concrete Luggage subclass (hold, 72L)
│   ├── LuggageFactory.java        # Rebuilds a preset bag from its category
│   └── Trip.java                  # Aggregate root: owns add / find / remove / move of items
├── policy/
│   ├── AirlinePolicy.java         # Abstract airline tier policy (3 BaggageAllowance objects)
│   ├── BaggageAllowance.java      # Value object: max count, weight and size for one kind of bag
│   ├── BudgetAirlinePolicy.java   # Strict personal-item-only tier (7 kg)
│   ├── StandardAirlinePolicy.java # 1 personal + 1 carry-on (10 kg) + 1 checked (23 kg)
│   ├── PremiumAirlinePolicy.java  # 1 personal + 1 carry-on (14 kg) + 2 checked (32 kg)
│   ├── AirlinePolicyFactory.java  # Factory + Flyweight pool: one shared policy per tier
│   ├── ComplianceSeverity.java    # Enum: PROHIBITED, ERROR, WARNING, TIP
│   ├── ComplianceFinding.java     # Immutable finding
│   ├── ComplianceRule.java        # Polymorphic rule interface
│   ├── AirlineLimitRule.java      # Checks bag counts, dimensions, and weights
│   ├── SecurityRule.java          # Checks >100ml cabin liquids & checked lithium batteries
│   └── CustomsProhibitionRule.java# Checks destination customs bans
├── service/
│   ├── CatalogRepository.java     # Interface: destinations + item templates
│   ├── DataRepository.java        # CatalogRepository loading local JSON from /data/
│   ├── PackingStrategy.java       # Strategy interface
│   ├── PackingStrategyFactory.java# Picks the strategy for a TripPurpose
│   ├── AbstractPackingStrategy.java # Template Method for starter lists
│   ├── BusinessPackingStrategy.java
│   ├── LeisurePackingStrategy.java
│   ├── OutdoorPackingStrategy.java
│   ├── TripObserver.java          # Observer interface
│   ├── FindingProvider.java       # Interface: getLatestFindings()
│   ├── CapacityObserver.java      # Monitors overflow / tight-fit per bag
│   ├── ComplianceObserver.java    # Runs all ComplianceRules on Trip updates
│   ├── LuggageAdviceProvider.java # Interface: recommended bag type + features
│   ├── TipProvider.java           # Interface: travel tips
│   ├── LuggageRecommender.java    # Observer: recommends bag type/size & features
│   ├── TravelTipsGenerator.java   # Observer: writes weather, fragile, destination & customs tips
│   └── TripSession.java           # Facade over the packing subsystem + Observer subject
├── persistence/
│   ├── TripStore.java             # Interface: save(snapshot) / load()
│   ├── JsonFileTripStore.java     # TripStore writing one local JSON file (atomic replace)
│   ├── TripSnapshot.java          # Saved form of a Trip; toTrip(catalog) rebuilds it
│   ├── LuggageSnapshot.java       # Saved form of one bag and its items
│   ├── ItemSnapshot.java          # Saved form of one item (keeps its id)
│   └── TripAutoSaver.java         # Observer: saves the trip after every change
└── web/
    ├── Main.java                  # Composition root: wires objects, reopens the saved trip, starts Javalin (port 8080)
    ├── ApiController.java         # One method per use case; maps HTTP routes to TripSession
    ├── ResponsePresenter.java     # Builds read-only response objects for the GUI
    └── dto/                       # Request/response records (CreateTripRequest, StateResponse, ...)

src/main/resources/public/
├── index.html                     # Page markup
├── style.css
└── js/
    ├── main.js                    # Creates the PackWiseGUI object
    ├── packwise-gui.js            # PackWiseGUI: the webpage as an object (one method per use case)
    ├── api-client.js              # ApiClient: HTTP calls to ApiController
    ├── item-menu.js               # ItemMenu: pop-up "move / edit / remove" menu
    └── ui-format.js               # UiFormat: labels, icons, escaping, bag illustration
```

---

## 4. Local REST API Contract (`ApiController.java`)

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/catalog` | Returns destinations, airline tiers, seasons, purposes, and item tags |
| `GET` | `/api/state` | Returns full current state (`trip`, `findings`, `advisory`) |
| `POST` | `/api/trip` | Creates a new `Trip` and generates its starter packing list |
| `POST` | `/api/items` | Adds a custom `PackableItem` to `UNPACKED` or a specified bag |
| `PUT` | `/api/items/{id}` | Updates an item's `weightKg`, `volumeL`, and optional `liquidMl` |
| `DELETE` | `/api/items/{id}` | Removes an item from unpacked list or any bag |
| `POST` | `/api/items/{id}/move` | Moves an item to `UNPACKED`, `personal-1`, `carryon-1`, or `checked-1` |

---

## 5. Verification & UML Deliverables
* **Automated Tests:** `src/test/java/com/packwise/` — `PackWiseTest` (use cases through `TripSession`), `ApiControllerTest` (server boundary), `TripTest` (model & factories), `PersistenceTest` (saving and restart). Run with `./mvnw test`.
* **UML Documentation & Images:** Located in `docs/uml/`:
  * `docs/uml/use-cases.md` + `docs/uml/images/use-case-diagram.svg`
  * `docs/uml/class-diagram.md` + `docs/uml/images/class-diagram.svg`
  * `docs/uml/sequence-diagrams.md` + `docs/uml/images/sequence-trip-setup.svg` & `sequence-move-item.svg`
