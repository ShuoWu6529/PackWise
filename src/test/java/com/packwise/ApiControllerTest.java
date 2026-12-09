package com.packwise;

import com.packwise.model.CapacityStatus;
import com.packwise.model.PackableItem;
import com.packwise.web.ApiController;
import com.packwise.web.dto.AddItemRequest;
import com.packwise.web.dto.AddLuggageRequest;
import com.packwise.web.dto.CatalogResponse;
import com.packwise.web.dto.CreateTripRequest;
import com.packwise.web.dto.LuggageView;
import com.packwise.web.dto.MoveItemRequest;
import com.packwise.web.dto.StateResponse;
import com.packwise.web.dto.UpdateItemRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the server-side boundary exactly as the PackWiseGUI calls it, one test per use case.
 */
class ApiControllerTest {

    private ApiController api;

    @BeforeEach
    void setUp() {
        api = new TestFixture().controller;
        api.createTrip(new CreateTripRequest("UK", "spring", "tourism", 3, "NORMAL"));
    }

    @Test
    void configureTripReturnsNewStarterList() {
        StateResponse state = api.createTrip(new CreateTripRequest("AU", "SUMMER", "OUTDOOR", 4, "BUDGET"));

        assertEquals("Australia", state.trip().destination().getName());
        assertEquals("BUDGET", state.trip().airlinePolicy().getTierCode());
        assertFalse(state.trip().unpackedItems().isEmpty());
        assertEquals(1, state.trip().luggageContainers().size(), "Budget includes only a personal item.");
        assertFalse(state.trip().aboveAllowedAmount());
    }

    @Test
    void configureTripRejectsUnknownSeason() {
        assertThrows(IllegalArgumentException.class,
                () -> api.createTrip(new CreateTripRequest("UK", "MONSOON", "TOURISM", 3, "NORMAL")));
    }

    @Test
    void addEditMoveAndRemoveItem() {
        StateResponse state = api.addItem(new AddItemRequest("GENERAL", "Tent", "Custom", 2.0, 15.0, 0, 0,
                List.of("fragile"), "UNPACKED"));
        PackableItem tent = state.trip().unpackedItems().stream()
                .filter(i -> i.getName().equals("Tent")).findFirst().orElseThrow();

        state = api.moveItem(tent.getId(), new MoveItemRequest("personal-1"));
        LuggageView personal = state.trip().luggageContainers().get(0);
        assertEquals(1, personal.items().size());
        assertEquals(CapacityStatus.TIGHT, personal.capacityStatus());

        state = api.updateItem(tent.getId(), new UpdateItemRequest(2.0, 20.0, null, null));
        assertEquals(CapacityStatus.OVERFLOW, state.trip().luggageContainers().get(0).capacityStatus());
        assertTrue(state.findings().stream().anyMatch(f -> f.getCategory().contains("Overflow")));

        state = api.deleteItem(tent.getId());
        assertTrue(state.trip().luggageContainers().get(0).items().isEmpty());
    }

    @Test
    void addAndRemoveExtraLuggage() {
        StateResponse state = api.addLuggage(new AddLuggageRequest("CHECKED_BAG"));
        assertEquals(3, state.trip().luggageContainers().size());
        assertTrue(state.trip().aboveAllowedAmount(), "Normal tier includes no checked bag.");
        assertTrue(state.findings().stream().anyMatch(f -> f.getCategory().equals("Extra Luggage Warning")));

        state = api.removeLuggage("checked-1");
        assertEquals(2, state.trip().luggageContainers().size());
        assertFalse(state.trip().aboveAllowedAmount());
        assertThrows(IllegalArgumentException.class, () -> api.removeLuggage("checked-1"));
    }

    @Test
    void viewComplianceAndTipsReturnsAdvice() {
        StateResponse state = api.getState();

        assertFalse(state.advisory().recommendedBagType().isBlank());
        assertFalse(state.advisory().tips().isEmpty());
    }

    @Test
    void catalogListsAllFormOptions() {
        CatalogResponse catalog = api.getCatalog();

        assertEquals(4, catalog.airlineTiers().size());
        assertEquals(4, catalog.seasons().size());
        assertFalse(catalog.destinations().isEmpty());
    }
}
