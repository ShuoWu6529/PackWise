# PackWise — Object-Oriented Travel Packing & Compliance Assistant

PackWise is a self-contained, locally run Object-Oriented Java application with a lightweight HTML/CSS/JS GUI. It generates context-aware starter packing lists, lets users pack items into separate luggage containers (`PersonalItem`, `CarryOn`, `CheckedBag`) with live **"Risk of Overflow!"** warnings, and validates bags against airline tier policies (`Budget`, `Standard`, `Premium`), aviation security rules, and destination customs bans.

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
./mvnw exec:java
```
**Windows (PowerShell / CMD):**
```cmd
mvnw.cmd exec:java
```
Then open **[http://localhost:8080](http://localhost:8080)** in your browser.

---

## Project Architecture & OOP Highlights

```text
src/main/java/com/packwise/
├── model/      # Trip, Destination, Dimensions, PackableItem, abstract Luggage (PersonalItem, CarryOn, CheckedBag)
├── policy/     # Abstract AirlinePolicy (Budget, Standard, Premium), AirlinePolicyFactory, ComplianceRule (AirlineLimitRule, SecurityRule, CustomsProhibitionRule)
├── service/    # PackingStrategy (Business, Leisure, Outdoor), TripObserver (CapacityObserver, ComplianceObserver, TipsEngine), DataRepository, TripSession
└── web/        # Main.java (Javalin local server wiring HTTP/JSON routes to OOP services)
```

* **Inheritance & Composition:** `Luggage` hierarchy (`PersonalItem`, `CarryOn`, `CheckedBag`) composed with `Dimensions` and `PackableItem`; `AirlinePolicy` hierarchy (`BudgetAirlinePolicy`, `StandardAirlinePolicy`, `PremiumAirlinePolicy`).
* **Strategy Pattern:** `PackingStrategy` implementations (`BusinessPackingStrategy`, `LeisurePackingStrategy`, `OutdoorPackingStrategy`).
* **Observer Pattern:** `TripSession` notifies `CapacityObserver`, `ComplianceObserver`, and `TipsEngine` whenever items are added, resized, or moved.
* **Polymorphic Rule Validation:** `ComplianceRule` interface evaluated uniformly across airline limits, liquid/lithium-battery security rules, and country customs bans.
* **Project Specification:** See [docs/SPECS.md](docs/SPECS.md) for full feature scope, package map, and API contract.
* **UML Documentation & Images:**
  * [Use Cases & Descriptions](docs/uml/use-cases.md) ([PNG](docs/uml/images/use-case-diagram.png) · [SVG](docs/uml/images/use-case-diagram.svg))
  * [Class Diagram](docs/uml/class-diagram.md) ([PNG](docs/uml/images/class-diagram.png) · [SVG](docs/uml/images/class-diagram.svg))
  * [Sequence Diagrams](docs/uml/sequence-diagrams.md) ([SD1 PNG](docs/uml/images/sequence-trip-setup.png) · [SD2 PNG](docs/uml/images/sequence-move-item.png))
