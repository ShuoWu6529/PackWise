# PackWise — UML Sequence Diagrams

## SD1: Configure Trip & Generate Starter Packing List (UC1)

![Sequence Diagram — Trip Setup](images/sequence-trip-setup.svg)

```mermaid
sequenceDiagram
    actor Traveler
    participant GUI as HTML/JS GUI
    participant Main as Javalin Main
    participant Session as TripSession
    participant Repo as DataRepository
    participant Factory as AirlinePolicyFactory
    participant Strategy as PackingStrategy
    participant Observers as TripObservers

    Traveler->>GUI: Select destination, season, purpose, days, airline tier
    GUI->>Main: POST /api/trip
    Main->>Session: createTrip(destCode, season, purpose, days, tier)
    Session->>Repo: findDestinationByCode(destCode)
    Repo-->>Session: Destination
    Session->>Factory: fromCode(tier)
    Factory-->>Session: AirlinePolicy
    Session->>Strategy: forPurpose(purpose).generateStarterList(...)
    Strategy-->>Session: List<PackableItem>
    Session->>Observers: onTripUpdated(trip)
    Main-->>GUI: 200 OK JSON (trip, findings, advisory)
    GUI-->>Traveler: Render starter list, luggage graphics & live tips
```

---

## SD2: Move Item Across Luggage & Live Compliance / Overflow Check (UC3 & UC4)

![Sequence Diagram — Move Item](images/sequence-move-item.svg)

```mermaid
sequenceDiagram
    actor Traveler
    participant GUI as HTML/JS GUI
    participant Main as Javalin Main
    participant Session as TripSession
    participant Bag as Luggage
    participant CapObs as CapacityObserver
    participant CompObs as ComplianceObserver
    participant Tips as TipsEngine

    Traveler->>GUI: Drag/Move item into Carry-On
    GUI->>Main: POST /api/items/{id}/move
    Main->>Session: moveItem(itemId, "carryon-1")
    Session->>Bag: addItem(item)
    Session->>CapObs: onTripUpdated(trip)
    CapObs->>Bag: isOverflowing() / getFillPercentage()
    Session->>CompObs: onTripUpdated(trip)
    CompObs->>CompObs: evaluate AirlineLimitRule, SecurityRule, CustomsProhibitionRule
    Session->>Tips: onTripUpdated(trip)
    Main-->>GUI: 200 OK JSON (trip, findings, advisory)
    GUI-->>Traveler: Update rising fill bar (Red if Overflow) & Live Tips
```
