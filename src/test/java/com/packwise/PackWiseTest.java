package com.packwise;

import com.packwise.model.ItemTag;
import com.packwise.model.Luggage;
import com.packwise.model.PackableItem;
import com.packwise.model.Season;
import com.packwise.model.TripPurpose;
import com.packwise.policy.AirlineLimitRule;
import com.packwise.policy.ComplianceFinding;
import com.packwise.policy.ComplianceSeverity;
import com.packwise.service.DataRepository;
import com.packwise.service.TripSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PackWiseTest {

    private TripSession session;

    @BeforeEach
    void setUp() {
        DataRepository repo = new DataRepository();
        session = new TripSession(repo);
    }

    private Luggage firstBagOfCategory(String category) {
        return session.getCurrentTrip().getLuggageContainers().stream()
                .filter(b -> b.getCategory().equals(category))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void airlineTiersInitializeCorrectStartingBags() {
        session.createTrip("US", Season.SUMMER, TripPurpose.TOURISM, 3, "BUDGET");
        assertEquals(1, session.getCurrentTrip().getLuggageContainers().size());
        assertFalse(AirlineLimitRule.isAboveAllowedAmount(session.getCurrentTrip()));

        session.createTrip("US", Season.SUMMER, TripPurpose.TOURISM, 3, "NORMAL");
        assertEquals(2, session.getCurrentTrip().getLuggageContainers().size());
        assertFalse(AirlineLimitRule.isAboveAllowedAmount(session.getCurrentTrip()));

        session.createTrip("JP", Season.WINTER, TripPurpose.BUSINESS, 5, "PREMIUM");
        assertEquals(3, session.getCurrentTrip().getLuggageContainers().size());
        assertFalse(AirlineLimitRule.isAboveAllowedAmount(session.getCurrentTrip()));

        session.createTrip("JP", Season.WINTER, TripPurpose.TOURISM, 10, "TRANSPACIFIC");
        assertEquals(4, session.getCurrentTrip().getLuggageContainers().size());
        assertFalse(AirlineLimitRule.isAboveAllowedAmount(session.getCurrentTrip()));
    }

    @Test
    void addingExtraLuggageTriggersAlwaysOnWarningEvenWhenEmpty() {
        session.createTrip("US", Season.SUMMER, TripPurpose.TOURISM, 3, "BUDGET");
        assertFalse(AirlineLimitRule.isAboveAllowedAmount(session.getCurrentTrip()));

        // Throw in an extra carry-on (empty) on a Budget ticket
        Luggage extra = session.addExtraLuggage("CARRY_ON");
        assertTrue(AirlineLimitRule.isAboveAllowedAmount(session.getCurrentTrip()));
        assertTrue(session.getAllFindings().stream()
                .anyMatch(f -> f.getSeverity() == ComplianceSeverity.WARNING
                        && f.getMessage().contains("You are carrying above the normally allowed amount")));

        // Removing the extra bag clears the warning
        session.removeLuggage(extra.getId());
        assertFalse(AirlineLimitRule.isAboveAllowedAmount(session.getCurrentTrip()));
    }

    @Test
    void starterListGeneratesItemsForTripContext() {
        session.createTrip("JP", Season.WINTER, TripPurpose.BUSINESS, 5, "PREMIUM");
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
        Luggage personal = firstBagOfCategory("PERSONAL_ITEM");
        PackableItem bulky = session.addCustomItem("Bulky Gear", "Custom", 3.0, 20.0, 0,
                EnumSet.noneOf(ItemTag.class), personal.getId());

        assertTrue(personal.isOverflowing());
        assertEquals("OVERFLOW", personal.getCapacityStatus());

        assertTrue(session.getAllFindings().stream()
                .anyMatch(f -> f.getCategory().contains("Overflow") && personal.getId().equals(f.getBagId())));

        // Resizing the item down should clear the overflow
        session.updateItemSizing(bulky.getId(), 2.0, 10.0, 0);
        assertFalse(personal.isOverflowing());
    }

    @Test
    void securityRuleFlagsOver100mlLiquidInCabinAndLithiumBatteryInChecked() {
        session.createTrip("UK", Season.FALL, TripPurpose.TOURISM, 4, "PREMIUM");
        Luggage carryOn = firstBagOfCategory("CARRY_ON");
        Luggage checked = firstBagOfCategory("CHECKED_BAG");

        PackableItem cologne = session.addCustomItem("Cologne 150ml", "Toiletries", 0.3, 0.3, 150,
                EnumSet.of(ItemTag.LIQUID), carryOn.getId());
        PackableItem battery = session.addCustomItem("Spare Power Bank", "Tech", 0.4, 0.5, 0,
                EnumSet.of(ItemTag.LITHIUM_BATTERY), checked.getId());

        List<ComplianceFinding> findings = session.getAllFindings();
        assertTrue(findings.stream().anyMatch(f -> f.getSeverity() == ComplianceSeverity.ERROR
                && f.getCategory().contains("Liquids")));
        assertTrue(findings.stream().anyMatch(f -> f.getSeverity() == ComplianceSeverity.ERROR
                && f.getCategory().contains("Lithium Battery")));

        // Swapping them into the right bags resolves both security errors
        session.moveItem(cologne.getId(), checked.getId());
        session.moveItem(battery.getId(), carryOn.getId());

        List<ComplianceFinding> afterSwap = session.getAllFindings();
        assertFalse(afterSwap.stream().anyMatch(f -> f.getCategory().contains("Liquids")));
        assertFalse(afterSwap.stream().anyMatch(f -> f.getCategory().contains("Lithium Battery")));
    }

    @Test
    void customsRuleProhibitsMeatEnteringJapan() {
        session.createTrip("JP", Season.SPRING, TripPurpose.TOURISM, 5, "PREMIUM");
        Luggage checked = firstBagOfCategory("CHECKED_BAG");
        session.addCustomItem("FOOD", "Beef Jerky", "Food", 0.2, 0.4, 0, 0,
                EnumSet.noneOf(ItemTag.class), checked.getId());

        assertTrue(session.getAllFindings().stream()
                .anyMatch(f -> f.getSeverity() == ComplianceSeverity.PROHIBITED
                        && f.getCategory().contains("Japan")));
    }

    @Test
    void batteryOver27000MahIsProhibitedAndWinterTipsAppear() {
        session.createTrip("JP", Season.WINTER, TripPurpose.BUSINESS, 5, "NORMAL");
        Luggage carryOn = firstBagOfCategory("CARRY_ON");
        session.addCustomItem("BATTERY", "Oversized Power Bank", "Battery", 0.8, 0.7, 0, 30000,
                EnumSet.noneOf(ItemTag.class), carryOn.getId());

        assertTrue(session.getAllFindings().stream()
                .anyMatch(f -> f.getSeverity() == ComplianceSeverity.PROHIBITED
                        && f.getMessage().contains("27,000 mAh")));
        assertTrue(session.getTipsEngine().getDynamicTips().stream()
                .anyMatch(t -> t.contains("In the winter, pack dense")));
        assertTrue(session.getTipsEngine().getDynamicTips().stream()
                .anyMatch(t -> t.contains("No meat products allowed without declaration")));
    }
}
