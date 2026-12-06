# PackWise — UML Diagrams & Use Cases

## 1. Use Cases

| ID | Use Case | Primary Actor | Summary |
|---|---|---|---|
| UC1 | Configure Trip & Generate Starter Pack | Traveler | Select destination, season, purpose, duration, and airline tier to generate a tailored starter packing list. |
| UC2 | Customize Packing List & Item Sizes | Traveler | Add new items (with optional liquid ml and regulatory tags), remove items, or manually adjust an item's weight and volume. |
| UC3 | Pack & Move Items Across Luggage Boxes | Traveler | Drag-and-drop or move items between Unpacked, Personal Item, Carry-On, and Checked Bag while monitoring live overflow bars. |
| UC4 | Review Compliance & Live Luggage Tips | Traveler | Inspect real-time airline tier weight/dimension/allowance checks, aviation security rules (liquids/batteries), destination customs bans, and recommended luggage specs. |

---

## 2. Class Diagram

```mermaid
classDiagram
    class TripSession {
        -DataRepository repository
        -List~TripObserver~ observers
        -Trip currentTrip
        +registerObserver(TripObserver)
        +createTrip(...) Trip
        +addCustomItem(...) PackableItem
        +updateItemSizing(...)
        +moveItem(itemId, targetContainerId)
        +removeItem(itemId)
    }

    class TripObserver {
        <<interface>>
        +onTripUpdated(Trip)
    }

    class CapacityObserver {
        +onTripUpdated(Trip)
        +getLatestFindings() List~ComplianceFinding~
    }

    class ComplianceObserver {
        -List~ComplianceRule~ rules
        +onTripUpdated(Trip)
        +getLatestFindings() List~ComplianceFinding~
    }

    class TipsEngine {
        +onTripUpdated(Trip)
        +getRecommendedBagType() String
        +getRecommendedFeatures() List~String~
        +getDynamicTips() List~String~
    }

    class Trip {
        -Destination destination
        -Season season
        -TripPurpose purpose
        -int durationDays
        -AirlinePolicy airlinePolicy
        -List~PackableItem~ unpackedItems
        -List~Luggage~ luggageContainers
    }

    class Luggage {
        <<abstract>>
        -String id
        -String name
        -Dimensions dimensions
        -double maxCapacityL
        -double emptyWeightKg
        -List~PackableItem~ items
        +getCategory()* String
        +isCabinBag()* boolean
        +isOverflowing() boolean
        +getTotalWeightKg() double
    }

    class PersonalItem
    class CarryOn
    class CheckedBag

    class Dimensions {
        -double heightCm
        -double widthCm
        -double depthCm
        +fitsWithin(Dimensions) boolean
    }

    class PackableItem {
        -String id
        -String name
        -double weightKg
        -double volumeL
        -int liquidMl
        -Set~ItemTag~ tags
    }

    class AirlinePolicy {
        <<abstract>>
        +getTierCode()* String
        +getMaxCarryOnWeightKg()* double
        +getMaxCheckedWeightKg()* double
    }

    class BudgetAirlinePolicy
    class StandardAirlinePolicy
    class PremiumAirlinePolicy

    class ComplianceRule {
        <<interface>>
        +evaluate(Trip) List~ComplianceFinding~
    }

    class AirlineLimitRule
    class SecurityRule
    class CustomsProhibitionRule

    class PackingStrategy {
        <<interface>>
        +generateStarterList(...) List~PackableItem~
    }

    class BusinessPackingStrategy
    class LeisurePackingStrategy
    class OutdoorPackingStrategy

    TripSession --> Trip
    TripSession o-- TripObserver
    TripObserver <|.. CapacityObserver
    TripObserver <|.. ComplianceObserver
    TripObserver <|.. TipsEngine

    Trip *-- Luggage
    Trip o-- PackableItem
    Trip --> AirlinePolicy
    Luggage *-- Dimensions
    Luggage o-- PackableItem
    Luggage <|-- PersonalItem
    Luggage <|-- CarryOn
    Luggage <|-- CheckedBag

    AirlinePolicy <|-- BudgetAirlinePolicy
    AirlinePolicy <|-- StandardAirlinePolicy
    AirlinePolicy <|-- PremiumAirlinePolicy

    ComplianceObserver o-- ComplianceRule
    ComplianceRule <|.. AirlineLimitRule
    ComplianceRule <|.. SecurityRule
    ComplianceRule <|.. CustomsProhibitionRule

    PackingStrategy <|.. BusinessPackingStrategy
    PackingStrategy <|.. LeisurePackingStrategy
    PackingStrategy <|.. OutdoorPackingStrategy
```

---

## 3. Sequence Diagram — Move Item & Live Compliance Update

```mermaid
sequenceDiagram
    actor User
    participant GUI as HTML/JS GUI
    participant Main as Javalin Main
    participant Session as TripSession
    participant Bag as Luggage
    participant CapObs as CapacityObserver
    participant CompObs as ComplianceObserver
    participant Tips as TipsEngine

    User->>GUI: Drag/Move item to Carry-On
    GUI->>Main: POST /api/items/{id}/move
    Main->>Session: moveItem(itemId, "carryon-1")
    Session->>Bag: addItem(item)
    Session->>CapObs: onTripUpdated(trip)
    CapObs->>Bag: isOverflowing() / getFillPercentage()
    Session->>CompObs: onTripUpdated(trip)
    CompObs->>CompObs: evaluate AirlineLimitRule, SecurityRule, CustomsProhibitionRule
    Session->>Tips: onTripUpdated(trip)
    Main-->>GUI: JSON (trip, findings, advisory)
    GUI-->>User: Update fill bar (Red if Overflow) & Live Tips
```
