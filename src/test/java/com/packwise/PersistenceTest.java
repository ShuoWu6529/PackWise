package com.packwise;

import com.packwise.model.ItemTag;
import com.packwise.model.Luggage;
import com.packwise.model.LuggageFactory;
import com.packwise.model.PackableItem;
import com.packwise.model.Season;
import com.packwise.model.Trip;
import com.packwise.model.TripPurpose;
import com.packwise.persistence.JsonFileTripStore;
import com.packwise.persistence.TripAutoSaver;
import com.packwise.persistence.TripSnapshot;
import com.packwise.web.ApiController;
import com.packwise.web.Main;
import com.packwise.web.dto.AddItemRequest;
import com.packwise.web.dto.AddLuggageRequest;
import com.packwise.web.dto.CreateTripRequest;
import com.packwise.web.dto.MoveItemRequest;
import com.packwise.web.dto.StateResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that the trip is saved after every change and comes back unchanged after a restart.
 */
class PersistenceTest {

    private Path tempDir;
    private Path dataFile;

    @BeforeEach
    void setUp() throws IOException {
        tempDir = Files.createTempDirectory("packwise-test");
        dataFile = tempDir.resolve("trip.json");
    }

    @AfterEach
    void tearDown() throws IOException {
        try (Stream<Path> paths = Files.walk(tempDir)) {
            for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(p);
            }
        }
    }

    @Test
    void tripSurvivesAnApplicationRestart() {
        ApiController firstRun = Main.buildApplication(dataFile);
        firstRun.createTrip(new CreateTripRequest("UK", "FALL", "TOURISM", 4, "PREMIUM"));
        StateResponse state = firstRun.addItem(new AddItemRequest("LIQUID", "Cologne 150ml", "Toiletries", 0.3, 0.3,
                150, 0, List.of(), "UNPACKED"));
        String cologneId = findItemId(state, "Cologne 150ml");
        firstRun.moveItem(cologneId, new MoveItemRequest("carryon-1"));
        state = firstRun.addItem(new AddItemRequest("BATTERY", "Power Bank", "Battery", 0.4, 0.5,
                0, 20000, List.of(), "UNPACKED"));
        String bankId = findItemId(state, "Power Bank");
        firstRun.addLuggage(new AddLuggageRequest("CARRY_ON"));
        firstRun.moveItem(bankId, new MoveItemRequest("carryon-2"));

        // "Restart": build a brand-new application on the same data file
        StateResponse reopened = Main.buildApplication(dataFile).getState();

        assertEquals("UK", reopened.trip().destination().getCode());
        assertEquals(Season.FALL, reopened.trip().season());
        assertEquals("PREMIUM", reopened.trip().airlinePolicy().getTierCode());
        assertTrue(reopened.trip().luggageContainers().get(1).items().stream()
                .anyMatch(i -> i.getId().equals(cologneId)), "Cologne must still be in the carry-on.");
        assertTrue(reopened.findings().stream().anyMatch(f -> f.getCategory().contains("Liquids")),
                "Checks must be recalculated for the reopened trip.");

        // The extra carry-on and the battery (type and capacity) come back too
        assertTrue(reopened.trip().aboveAllowedAmount());
        PackableItem bank = reopened.trip().luggageContainers().stream()
                .filter(b -> b.id().equals("carryon-2")).findFirst().orElseThrow()
                .items().get(0);
        assertEquals(bankId, bank.getId());
        assertEquals("BATTERY", bank.getItemType());
        assertEquals(20000, bank.getBatteryMah());
    }

    @Test
    void snapshotKeepsEveryItemInItsContainer() {
        TestFixture app = new TestFixture();
        app.session.createTrip("JP", Season.WINTER, TripPurpose.BUSINESS, 5, "NORMAL");
        Trip original = app.session.getCurrentTrip();
        PackableItem first = original.getUnpackedItems().get(0);
        app.session.moveItem(first.getId(), "personal-1");
        app.session.updateItemSizing(first.getId(), 1.25, 3.5, null);

        JsonFileTripStore store = new JsonFileTripStore(dataFile);
        store.save(TripSnapshot.from(original));
        Trip restored = store.load().orElseThrow().toTrip(app.catalog);

        assertEquals(ids(original.getUnpackedItems()), ids(restored.getUnpackedItems()));
        for (int i = 0; i < original.getLuggageContainers().size(); i++) {
            Luggage before = original.getLuggageContainers().get(i);
            Luggage after = restored.getLuggageContainers().get(i);
            assertEquals(before.getId(), after.getId());
            assertEquals(before.getCategory(), after.getCategory());
            assertEquals(ids(before.getItems()), ids(after.getItems()));
        }
        PackableItem restoredFirst = restored.findItem(first.getId()).orElseThrow();
        assertEquals(1.25, restoredFirst.getWeightKg());
        assertEquals(3.5, restoredFirst.getVolumeL());
    }

    @Test
    void autoSaverWritesTheFileAfterEveryChange() {
        TestFixture app = new TestFixture();
        JsonFileTripStore store = new JsonFileTripStore(dataFile);
        app.session.registerObserver(new TripAutoSaver(store));

        app.session.createTrip("US", Season.SUMMER, TripPurpose.OUTDOOR, 3, "PREMIUM");
        assertTrue(Files.exists(dataFile));

        PackableItem tent = app.session.addCustomItem("Tent", "Outdoor", 2.0, 12.0, 0,
                EnumSet.noneOf(ItemTag.class), "checked-1");
        TripSnapshot saved = store.load().orElseThrow();
        assertTrue(saved.luggage().get(2).items().stream().anyMatch(i -> i.id().equals(tent.getId())));

        app.session.removeItem(tent.getId());
        assertFalse(store.load().orElseThrow().luggage().get(2).items().stream()
                .anyMatch(i -> i.id().equals(tent.getId())));
    }

    @Test
    void missingFileMeansNothingSavedYet() {
        assertTrue(new JsonFileTripStore(dataFile).load().isEmpty());
    }

    @Test
    void unreadableFileIsReportedAndAppStartsFresh() throws IOException {
        Files.writeString(dataFile, "{ this is not json");

        assertThrows(IllegalStateException.class, () -> new JsonFileTripStore(dataFile).load());
        StateResponse state = Main.buildApplication(dataFile).getState();
        assertEquals("JP", state.trip().destination().getCode(), "Falls back to the example trip.");
    }

    @Test
    void unknownOrMismatchedBagsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> LuggageFactory.restore("TRUNK", "trunk-1"));
        assertThrows(IllegalArgumentException.class, () -> LuggageFactory.restore("CARRY_ON", "checked-1"));
        assertEquals("carryon-3", LuggageFactory.restore("carry_on", "carryon-3").getId());
    }

    private static String findItemId(StateResponse state, String name) {
        return state.trip().unpackedItems().stream()
                .filter(i -> i.getName().equals(name)).findFirst().orElseThrow().getId();
    }

    private static List<String> ids(List<PackableItem> items) {
        return items.stream().map(PackableItem::getId).toList();
    }
}
