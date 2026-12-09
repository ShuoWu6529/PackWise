package com.packwise;

import com.packwise.model.ItemTag;
import com.packwise.model.Luggage;
import com.packwise.model.PackableItem;
import com.packwise.model.Season;
import com.packwise.model.TripPurpose;
import com.packwise.model.CapacityStatus;
import com.packwise.policy.ComplianceFinding;
import com.packwise.policy.ComplianceSeverity;
import com.packwise.service.TripSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Use-case level tests: each test drives TripSession the way the GUI does and checks
 * what the observers report back.
 */
class PackWiseTest {

    private TestFixture app;
    private TripSession session;

    @BeforeEach
    void setUp() {
        app = new TestFixture();
        session = app.session;
    }

    @Test
    void starterListGeneratesItemsForTripContext() {
        session.createTrip("JP", Season.WINTER, TripPurpose.BUSINESS, 5, "NORMAL");
        List<PackableItem> unpacked = session.getCurrentTrip().getUnpackedItems();

        assertFalse(unpacked.isEmpty(), "Starter packing list should not be empty.");
        assertTrue(unpacked.stream().anyMatch(i -> i.getName().contains("Winter Coat")),
                "Winter trip should include a winter coat.");
        assertTrue(unpacked.stream().anyMatch(i -> i.getName().contains("Laptop")),
                "Business trip should include a laptop.");
    }

    @Test
    void overpackingPersonalItemTriggersOverflowAlert() {
        session.createTrip("US", Season.SUMMER, TripPurpose.TOURISM, 3, "NORMAL");
        PackableItem bulky = session.addCustomItem("Bulky Gear", "Custom", 3.0, 20.0, 0,
                EnumSet.noneOf(ItemTag.class), "personal-1");

        Luggage personal = session.getCurrentTrip().findLuggageById("personal-1").orElseThrow();
        assertTrue(personal.isOverflowing());
        assertEquals(CapacityStatus.OVERFLOW, personal.getCapacityStatus());

        assertTrue(app.allFindings().stream()
                .anyMatch(f -> f.getCategory().contains("Overflow") && "personal-1".equals(f.getBagId())));

        // Resizing the item down should clear the overflow
        session.updateItemSizing(bulky.getId(), 2.0, 10.0, 0);
        assertFalse(personal.isOverflowing());
        assertFalse(app.allFindings().stream().anyMatch(f -> f.getCategory().contains("Overflow")));
    }

    @Test
    void securityRuleFlagsOver100mlLiquidInCabinAndLithiumBatteryInChecked() {
        session.createTrip("UK", Season.FALL, TripPurpose.TOURISM, 4, "PREMIUM");

        PackableItem cologne = session.addCustomItem("Cologne 150ml", "Toiletries", 0.3, 0.3, 150,
                EnumSet.of(ItemTag.LIQUID), "carryon-1");
        PackableItem battery = session.addCustomItem("Spare Power Bank", "Tech", 0.4, 0.5, 0,
                EnumSet.of(ItemTag.LITHIUM_BATTERY), "checked-1");

        List<ComplianceFinding> findings = app.allFindings();
        assertTrue(findings.stream().anyMatch(f -> f.getSeverity() == ComplianceSeverity.ERROR
                && f.getCategory().contains("Liquids")));
        assertTrue(findings.stream().anyMatch(f -> f.getSeverity() == ComplianceSeverity.ERROR
                && f.getCategory().contains("Lithium Battery")));

        // Swapping them into the right bags resolves both security errors
        session.moveItem(cologne.getId(), "checked-1");
        session.moveItem(battery.getId(), "carryon-1");

        List<ComplianceFinding> afterSwap = app.allFindings();
        assertFalse(afterSwap.stream().anyMatch(f -> f.getCategory().contains("Liquids")));
        assertFalse(afterSwap.stream().anyMatch(f -> f.getCategory().contains("Lithium Battery")));
    }

    @Test
    void customsRuleProhibitsMeatEnteringJapan() {
        session.createTrip("JP", Season.SPRING, TripPurpose.TOURISM, 5, "PREMIUM");
        // The FOOD item type tags the item as restricted food on its own
        session.addCustomItem("FOOD", "Beef Jerky", "Food", 0.2, 0.4, 0, 0,
                EnumSet.noneOf(ItemTag.class), "checked-1");

        assertTrue(app.allFindings().stream()
                .anyMatch(f -> f.getSeverity() == ComplianceSeverity.PROHIBITED
                        && f.getCategory().contains("Japan")));
    }

    @Test
    void airlineTiersStartWithTheBagsTheyInclude() {
        assertStartingBags("BUDGET", 1);
        assertStartingBags("NORMAL", 2);
        assertStartingBags("PREMIUM", 3);
        assertStartingBags("TRANSPACIFIC", 4);
        assertTrue(session.getCurrentTrip().findLuggageById("checked-2").isPresent());
    }

    private void assertStartingBags(String tier, int expectedBags) {
        session.createTrip("US", Season.SUMMER, TripPurpose.TOURISM, 3, tier);
        assertEquals(expectedBags, session.getCurrentTrip().getLuggageContainers().size(), tier);
        assertFalse(session.getCurrentTrip().exceedsBaggageAllowance(), tier);
        assertFalse(app.allFindings().stream().anyMatch(f -> f.getCategory().equals("Extra Luggage Warning")), tier);
    }

    @Test
    void addingExtraLuggageTriggersAlwaysOnWarningEvenWhenEmpty() {
        session.createTrip("US", Season.SUMMER, TripPurpose.TOURISM, 3, "BUDGET");

        // An empty carry-on on a Budget ticket is already above the allowance
        Luggage extra = session.addExtraLuggage("CARRY_ON");
        assertEquals("carryon-1", extra.getId());
        assertTrue(session.getCurrentTrip().exceedsBaggageAllowance());
        assertTrue(app.allFindings().stream()
                .anyMatch(f -> f.getSeverity() == ComplianceSeverity.WARNING
                        && f.getCategory().equals("Extra Luggage Warning")
                        && f.getMessage().contains("Budget Airline")
                        && f.getMessage().contains("Carry-Ons: 1/0")));

        // Removing the extra bag clears the warning
        session.removeLuggage(extra.getId());
        assertFalse(session.getCurrentTrip().exceedsBaggageAllowance());
        assertFalse(app.allFindings().stream().anyMatch(f -> f.getCategory().equals("Extra Luggage Warning")));
    }

    @Test
    void removingABagReturnsItsItemsToTheToPackList() {
        session.createTrip("US", Season.SUMMER, TripPurpose.TOURISM, 3, "NORMAL");
        Luggage second = session.addExtraLuggage("CARRY_ON");
        assertEquals("carryon-2", second.getId());
        assertEquals("Carry-On Spinner #2 (38L)", second.getName());
        PackableItem shoes = session.addCustomItem("Sneakers", "Footwear", 0.9, 4.0, 0,
                EnumSet.noneOf(ItemTag.class), second.getId());

        session.removeLuggage(second.getId());

        assertTrue(session.getCurrentTrip().getUnpackedItems().contains(shoes));
        assertTrue(session.getCurrentTrip().findLuggageById("carryon-2").isEmpty());
    }

    @Test
    void batteryOver27000MahIsProhibitedAndSeasonalTipsAppear() {
        session.createTrip("JP", Season.WINTER, TripPurpose.BUSINESS, 5, "NORMAL");
        PackableItem bank = session.addCustomItem("BATTERY", "Oversized Power Bank", "Battery", 0.8, 0.7, 0, 30000,
                EnumSet.noneOf(ItemTag.class), "carryon-1");

        assertTrue(app.allFindings().stream()
                .anyMatch(f -> f.getSeverity() == ComplianceSeverity.PROHIBITED
                        && f.getMessage().contains("27,000 mAh")));
        List<String> tips = app.tipsGenerator.getTips();
        assertTrue(tips.stream().anyMatch(t -> t.contains("In the winter, pack dense")));
        assertTrue(tips.stream().anyMatch(t -> t.startsWith("Power banks must be under 27,000 mAh")));

        // Resizing the battery below the limit clears the finding
        session.updateItemSizing(bank.getId(), 0.8, 0.7, null, 20000);
        assertFalse(app.allFindings().stream().anyMatch(f -> f.getMessage().contains("27,000 mAh")));
    }

    @Test
    void airlineWeightLimitComesFromTheBagsOwnAllowance() {
        session.createTrip("US", Season.SUMMER, TripPurpose.TOURISM, 3, "BUDGET");
        // Budget personal item limit is 7 kg; backpack itself weighs 0.7 kg
        session.addCustomItem("Heavy Books", "Custom", 6.5, 4.0, 0,
                EnumSet.noneOf(ItemTag.class), "personal-1");

        assertTrue(app.allFindings().stream()
                .anyMatch(f -> f.getCategory().equals("Airline Weight") && "personal-1".equals(f.getBagId())));
    }

    @Test
    void removingAnItemDeletesItFromTheTrip() {
        session.createTrip("UK", Season.SPRING, TripPurpose.BUSINESS, 2, "NORMAL");
        PackableItem item = session.addCustomItem("Scarf", "Clothing", 0.2, 0.5, 0,
                EnumSet.noneOf(ItemTag.class), "carryon-1");

        session.removeItem(item.getId());

        assertTrue(session.getCurrentTrip().findItem(item.getId()).isEmpty());
    }

    @Test
    void luggageRecommenderSuggestsWaterproofBagAndPurposeFeatureForOutdoorTrips() {
        session.createTrip("AU", Season.SUMMER, TripPurpose.OUTDOOR, 4, "NORMAL");

        List<String> features = app.luggageRecommender.getRecommendedFeatures();
        assertTrue(features.stream().anyMatch(f -> f.contains("Waterproof")));
        assertTrue(features.contains(TripPurpose.OUTDOOR.getLuggageFeature().orElseThrow()));
    }

    @Test
    void luggageRecommenderSizesBagToPackingList() {
        session.createTrip("UK", Season.SUMMER, TripPurpose.TOURISM, 1, "NORMAL");
        session.addCustomItem("Huge Duffel Contents", "Custom", 5.0, 40.0, 0,
                EnumSet.noneOf(ItemTag.class), "UNPACKED");

        assertTrue(app.luggageRecommender.getRecommendedBagType().startsWith("Checked Suitcase"));
    }

    @Test
    void tipsGeneratorAddsFragileAndCustomsTips() {
        session.createTrip("JP", Season.WINTER, TripPurpose.BUSINESS, 3, "PREMIUM");
        session.addCustomItem("Glass Vase", "Gift", 1.0, 2.0, 0, EnumSet.of(ItemTag.FRAGILE), "checked-1");

        List<String> tips = app.tipsGenerator.getTips();
        assertTrue(tips.stream().anyMatch(t -> t.contains("fragile")));
        assertTrue(tips.stream().anyMatch(t -> t.startsWith("No meat products allowed without declaration (Japan)")));
    }
}
