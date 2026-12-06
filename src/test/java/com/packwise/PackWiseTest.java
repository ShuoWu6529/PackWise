package com.packwise;

import com.packwise.model.ItemTag;
import com.packwise.model.Luggage;
import com.packwise.model.PackableItem;
import com.packwise.model.Season;
import com.packwise.model.TripPurpose;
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
        assertEquals("OVERFLOW", personal.getCapacityStatus());

        assertTrue(session.getAllFindings().stream()
                .anyMatch(f -> f.getCategory().contains("Overflow") && "personal-1".equals(f.getBagId())));

        // Resizing the item down should clear the overflow
        session.updateItemSizing(bulky.getId(), 2.0, 10.0, 0);
        assertFalse(personal.isOverflowing());
    }

    @Test
    void securityRuleFlagsOver100mlLiquidInCabinAndLithiumBatteryInChecked() {
        session.createTrip("UK", Season.FALL, TripPurpose.LEISURE, 4, "STANDARD");

        PackableItem cologne = session.addCustomItem("Cologne 150ml", "Toiletries", 0.3, 0.3, 150,
                EnumSet.of(ItemTag.LIQUID), "carryon-1");
        PackableItem battery = session.addCustomItem("Spare Power Bank", "Tech", 0.4, 0.5, 0,
                EnumSet.of(ItemTag.LITHIUM_BATTERY), "checked-1");

        List<ComplianceFinding> findings = session.getAllFindings();
        assertTrue(findings.stream().anyMatch(f -> f.getSeverity() == ComplianceSeverity.ERROR
                && f.getCategory().contains("Liquids")));
        assertTrue(findings.stream().anyMatch(f -> f.getSeverity() == ComplianceSeverity.ERROR
                && f.getCategory().contains("Lithium Battery")));

        // Swapping them into the right bags resolves both security errors
        session.moveItem(cologne.getId(), "checked-1");
        session.moveItem(battery.getId(), "carryon-1");

        List<ComplianceFinding> afterSwap = session.getAllFindings();
        assertFalse(afterSwap.stream().anyMatch(f -> f.getCategory().contains("Liquids")));
        assertFalse(afterSwap.stream().anyMatch(f -> f.getCategory().contains("Lithium Battery")));
    }

    @Test
    void customsRuleProhibitsMeatEnteringJapan() {
        session.createTrip("JP", Season.SPRING, TripPurpose.LEISURE, 5, "STANDARD");
        session.addCustomItem("Beef Jerky", "Food", 0.2, 0.4, 0,
                EnumSet.of(ItemTag.PROHIBITED_FOOD), "checked-1");

        assertTrue(session.getAllFindings().stream()
                .anyMatch(f -> f.getSeverity() == ComplianceSeverity.PROHIBITED
                        && f.getCategory().contains("Japan")));
    }

    @Test
    void budgetAirlineWarnsWhenCarryOnIsUsed() {
        session.createTrip("US", Season.SUMMER, TripPurpose.LEISURE, 3, "BUDGET");
        session.addCustomItem("Jacket", "Clothing", 1.0, 3.0, 0,
                EnumSet.noneOf(ItemTag.class), "carryon-1");

        assertTrue(session.getAllFindings().stream()
                .anyMatch(f -> f.getCategory().equals("Airline Allowance")
                        && f.getMessage().contains("Budget Airline")));
    }
}
