# PackWise — UML Class Diagram

![PackWise Class Diagram](images/class-diagram.svg)

---

## OOP Relationships & Design Patterns Summary

| Pattern / Principle | Participating Classes | Role in PackWise |
|---|---|---|
| **Inheritance & Polymorphism** | `Luggage` (abstract) → `PersonalItem`, `CarryOn`, `CheckedBag` | Shared volume/weight/overflow logic in `Luggage`; polymorphic `getCategory()` and `isCabinBag()`. |
| **Inheritance & Factory Method** | `AirlinePolicy` (abstract) → `BudgetAirlinePolicy`, `StandardAirlinePolicy`, `PremiumAirlinePolicy`; `AirlinePolicyFactory` | Encapsulates per-tier bag counts, weight caps, and dimension limits. |
| **Composition** | `Trip` `*--` `Luggage`; `Luggage` `*--` `Dimensions` | Lifecycle-bound domain objects with clean encapsulation. |
| **Strategy Pattern** | `PackingStrategy` → `AbstractPackingStrategy` → `BusinessPackingStrategy`, `LeisurePackingStrategy`, `OutdoorPackingStrategy` | Swaps starter-list generation logic cleanly by `TripPurpose`. |
| **Observer Pattern** | `TripSession` (Subject) → `TripObserver` → `CapacityObserver`, `ComplianceObserver`, `TipsEngine` | Automatically refreshes overflow alerts, compliance findings, and luggage tips on every mutation. |
| **Polymorphic Policy Rules** | `ComplianceRule` → `AirlineLimitRule`, `SecurityRule`, `CustomsProhibitionRule` | Evaluates heterogeneous rules uniformly into `List<ComplianceFinding>`. |

---

## Mermaid Source (Editable)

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

    class CapacityObserver
    class ComplianceObserver
    class TipsEngine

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
    class AirlinePolicyFactory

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

    AirlinePolicyFactory ..> AirlinePolicy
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
