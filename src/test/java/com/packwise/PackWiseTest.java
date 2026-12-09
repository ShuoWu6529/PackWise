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
        session.createTrip("JP", Season.WINTER, TripPurpose.BUSINESS, 5, "STANDARD");
        List<PackableItem> unpacked = session.getCurrentTrip().getUnpackedItems();

        assertFalse(unpacked.isEmpty(), "Starter packing list should not be empty.");
        assertTrue(unpacked.stream().anyMatch(i -> i.getName().contains("Winter Coat")),
                "Winter trip should include a winter coat.");
        assertTrue(unpacked.stream().anyMatch(i -> i.getName().contains("Laptop")),
                "Business trip should include a laptop.");
    }

    @Test
    void overpackingPersonalItemTriggersOverflowAlert() {
        session.createTrip("US", Season.SUMMER, TripPurpose.LEISURE, 3, "STANDARD");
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
        session.createTrip("UK", Season.FALL, TripPurpose.LEISURE, 4, "STANDARD");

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
        session.createTrip("JP", Season.SPRING, TripPurpose.LEISURE, 5, "STANDARD");
        session.addCustomItem("Beef Jerky", "Food", 0.2, 0.4, 0,
                EnumSet.of(ItemTag.PROHIBITED_FOOD), "checked-1");

        assertTrue(app.allFindings().stream()
                .anyMatch(f -> f.getSeverity() == ComplianceSeverity.PROHIBITED
                        && f.getCategory().contains("Japan")));
    }

    @Test
    void budgetAirlineWarnsWhenCarryOnIsUsed() {
        session.createTrip("US", Season.SUMMER, TripPurpose.LEISURE, 3, "BUDGET");
        session.addCustomItem("Jacket", "Clothing", 1.0, 3.0, 0,
                EnumSet.noneOf(ItemTag.class), "carryon-1");

        assertTrue(app.allFindings().stream()
                .anyMatch(f -> f.getCategory().equals("Airline Allowance")
                        && f.getMessage().contains("Budget Airline")
                        && f.getMessage().contains("carry-on bag")));
    }

    @Test
    void airlineWeightLimitComesFromTheBagsOwnAllowance() {
        session.createTrip("US", Season.SUMMER, TripPurpose.LEISURE, 3, "BUDGET");
        // Budget personal item limit is 7 kg; backpack itself weighs 0.7 kg
        session.addCustomItem("Heavy Books", "Custom", 6.5, 4.0, 0,
                EnumSet.noneOf(ItemTag.class), "personal-1");

        assertTrue(app.allFindings().stream()
                .anyMatch(f -> f.getCategory().equals("Airline Weight") && "personal-1".equals(f.getBagId())));
    }

    @Test
    void removingAnItemDeletesItFromTheTrip() {
        session.createTrip("UK", Season.SPRING, TripPurpose.BUSINESS, 2, "STANDARD");
        PackableItem item = session.addCustomItem("Scarf", "Clothing", 0.2, 0.5, 0,
                EnumSet.noneOf(ItemTag.class), "carryon-1");

        session.removeItem(item.getId());

        assertTrue(session.getCurrentTrip().findItem(item.getId()).isEmpty());
    }

    @Test
    void luggageRecommenderSuggestsWaterproofBagAndPurposeFeatureForOutdoorTrips() {
        session.createTrip("AU", Season.SUMMER, TripPurpose.OUTDOOR, 4, "STANDARD");

        List<String> features = app.luggageRecommender.getRecommendedFeatures();
        assertTrue(features.stream().anyMatch(f -> f.contains("Waterproof")));
        assertTrue(features.contains(TripPurpose.OUTDOOR.getLuggageFeature().orElseThrow()));
    }

    @Test
    void luggageRecommenderSizesBagToPackingList() {
        session.createTrip("UK", Season.SUMMER, TripPurpose.LEISURE, 1, "STANDARD");
        session.addCustomItem("Huge Duffel Contents", "Custom", 5.0, 40.0, 0,
                EnumSet.noneOf(ItemTag.class), "UNPACKED");

        assertTrue(app.luggageRecommender.getRecommendedBagType().startsWith("Checked Suitcase"));
    }

    @Test
    void tipsGeneratorAddsFragileAndCustomsTips() {
        session.createTrip("JP", Season.WINTER, TripPurpose.BUSINESS, 3, "STANDARD");
        session.addCustomItem("Glass Vase", "Gift", 1.0, 2.0, 0, EnumSet.of(ItemTag.FRAGILE), "checked-1");

        List<String> tips = app.tipsGenerator.getTips();
        assertTrue(tips.stream().anyMatch(t -> t.contains("fragile")));
        assertTrue(tips.stream().anyMatch(t -> t.startsWith("Customs note (Japan)")));
    }
}
