# PackWise — Object-Oriented Travel Packing & Compliance Assistant

PackWise is a self-contained, locally run Object-Oriented Java application with a lightweight HTML/CSS/JS GUI. It generates context-aware starter packing lists, lets users pack items into separate luggage containers (`PersonalItem`, `CarryOn`, `CheckedBag`) with live **"Risk of Overflow!"** warnings, and validates bags against airline tier policies (`Budget`, `Normal`, `Premium`, `Transpacific`), aviation security rules, and destination customs bans.

---

## Quick Setup & Run (For Graders & Teammates)

All dependencies (Javalin, Jackson, SLF4J, JUnit 5) are managed automatically via **`pom.xml`** and the included **Maven Wrapper (`mvnw` / `mvnw.cmd`)**. You only need **Java 21+** installed—no manual Maven or JAR setup required.

### 1. Check Java Version
```bash
java -version   # Requires Java 21 or higher
```
*(macOS with Homebrew: `brew install openjdk@21`)*

### 2. Run Unit Tests
**macOS / Linux:**
```bash
./mvnw test
```
**Windows (PowerShell / CMD):**
```cmd
mvnw.cmd test
```

### 3. Start the Application
**macOS / Linux:**
```bash
./mvnw clean compile exec:java
```
**Windows (PowerShell / CMD):**
```cmd
mvnw.cmd clean compile exec:java
```
Then open **[http://localhost:8080](http://localhost:8080)** in your browser. Stop the server with **Ctrl+C**.

### 4. Where Your Trip Is Saved
PackWise saves your trip automatically after every change and reopens it the next time you start the app.
* **Location:** `~/.packwise/trip.json` (on Windows: `C:\Users\<you>\.packwise\trip.json`). The exact path is printed when the server starts.
* **Start fresh:** stop the server and delete that file; the app reopens on the example trip.
* **Use another file:** `./mvnw clean compile exec:java -Dpackwise.dataFile=/path/to/trip.json`

---

## Project Architecture & OOP Highlights

```text
src/main/java/com/packwise/
├── model/      # Trip, Destination, Dimensions, PackableItem (LiquidItem, BatteryItem), ItemTemplate, CapacityStatus, abstract Luggage (PersonalItem, CarryOn, CheckedBag)
├── policy/     # Abstract AirlinePolicy (Budget, Normal, Premium, Transpacific) + BaggageAllowance, AirlinePolicyFactory, ComplianceRule (AirlineLimitRule, SecurityRule, CustomsProhibitionRule)
├── persistence/# TripStore + JsonFileTripStore, TripSnapshot (+ LuggageSnapshot, ItemSnapshot), TripAutoSaver
├── service/    # TripSession, TripObserver (CapacityObserver, ComplianceObserver, LuggageRecommender, TravelTipsGenerator), FindingProvider / LuggageAdviceProvider / TipProvider, CatalogRepository/DataRepository, PackingStrategy + PackingStrategyFactory
└── web/        # Main (composition root), ApiController, ResponsePresenter, dto/ request & response records
src/main/resources/public/js/
                # PackWiseGUI (the webpage object), ApiClient, ItemMenu, UiFormat, main.js
```

* **GUI as an object:** the webpage is one `PackWiseGUI` object (`js/packwise-gui.js`). Its private fields are the page components; each public method is one use case (`configureTrip`, `addItem`, `editItemSize`, `removeItem`, `moveItem`, `viewComplianceAndTips`). It talks to the server only through an `ApiClient` object.
* **Inheritance & Polymorphism:** `Luggage` hierarchy (`PersonalItem`, `CarryOn`, `CheckedBag`); each bag picks its own `BaggageAllowance` from the `AirlinePolicy` hierarchy (`BudgetAirlinePolicy`, `StandardAirlinePolicy`, `PremiumAirlinePolicy`, `TranspacificAirlinePolicy`), so no class switches on bag type.
* **Composition & Aggregation:** `Trip` is composed of its `Luggage`; `Luggage` is composed of `Dimensions` and aggregates the `PackableItem`s packed in it.
* **Strategy + Template Method:** `PackingStrategy` implementations (`BusinessPackingStrategy`, `TourismPackingStrategy`, `OutdoorPackingStrategy`) share the `AbstractPackingStrategy` skeleton; `PackingStrategyFactory` chooses one per trip purpose.
* **Factory (creational):** `AirlinePolicyFactory`, `PackingStrategyFactory`, `PackableItemFactory`, `LuggageFactory` and each bag's `createDefault(number)`.
* **Flyweight (structural):** `AirlinePolicyFactory` keeps a pool with one shared, immutable `AirlinePolicy` per tier and returns it to every trip instead of creating new objects.
* **Facade (structural):** `TripSession` gives callers one simple method per action (`createTrip`, `addCustomItem`, `moveItem`, ...) and hides the catalog, factories, strategy, `Trip`, bags and observers behind it.
* **Observer Pattern:** `TripSession` notifies every registered `TripObserver` (`CapacityObserver`, `ComplianceObserver`, `LuggageRecommender`, `TravelTipsGenerator`, `TripAutoSaver`) whenever items are added, resized, moved or removed.
* **Persistence:** `TripAutoSaver` (an observer) saves a `TripSnapshot` through the `TripStore` interface after every change; `JsonFileTripStore` writes it atomically to a local JSON file, and `Main` reopens it on startup.
* **SOLID:** small single-purpose classes (SRP); new rules, bags or tiers are added as new classes (OCP); subclasses are fully substitutable (LSP); purpose-specific advice lives in `TripPurpose`, so adding a purpose needs no if-chain edits (OCP); small interfaces `TripObserver`, `FindingProvider`, `LuggageAdviceProvider`, `TipProvider`, `ComplianceRule`, `CatalogRepository` (ISP); `TripSession` and `ResponsePresenter` depend only on those abstractions, wired in `Main` (DIP).
* **Project Specification:** See [docs/SPECS.md](docs/SPECS.md) for full feature scope, package map, and API contract.
* **UML Documentation & Images:**
  * [Use Cases & Descriptions](docs/uml/use-cases.md) ([PNG](docs/uml/images/use-case-diagram.png) · [SVG](docs/uml/images/use-case-diagram.svg))
  * [Class Diagram](docs/uml/class-diagram.md) ([PNG](docs/uml/images/class-diagram.png) · [SVG](docs/uml/images/class-diagram.svg))
  * [Sequence Diagrams](docs/uml/sequence-diagrams.md) ([SD1 PNG](docs/uml/images/sequence-trip-setup.png) · [SD2 PNG](docs/uml/images/sequence-move-item.png))
