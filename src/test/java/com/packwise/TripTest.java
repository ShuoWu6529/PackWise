package com.packwise;

import com.packwise.model.BatteryItem;
import com.packwise.model.CarryOn;
import com.packwise.model.CheckedBag;
import com.packwise.model.Destination;
import com.packwise.model.ItemTag;
import com.packwise.model.ItemTemplate;
import com.packwise.model.LiquidItem;
import com.packwise.model.PackableItem;
import com.packwise.model.PackableItemFactory;
import com.packwise.model.PersonalItem;
import com.packwise.model.Season;
import com.packwise.model.Trip;
import com.packwise.model.TripPurpose;
import com.packwise.policy.AirlinePolicy;
import com.packwise.policy.AirlinePolicyFactory;
import com.packwise.policy.PremiumAirlinePolicy;
import com.packwise.policy.TranspacificAirlinePolicy;
import com.packwise.service.BusinessPackingStrategy;
import com.packwise.service.OutdoorPackingStrategy;
import com.packwise.service.PackingStrategyFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the model classes and the two factories.
 */
class TripTest {

    private Trip trip;
    private PackableItem shirt;

    @BeforeEach
    void setUp() {
        Destination destination = new Destination("XX", "Testland", List.of(Season.SPRING), List.of(),
                List.of(ItemTag.PROHIBITED_FOOD), "No meat.", "Bring a map.");
        trip = new Trip(destination, Season.SPRING, TripPurpose.TOURISM, 3, AirlinePolicyFactory.fromCode("PREMIUM"));
        trip.addLuggage(PersonalItem.createDefault(1));
        trip.addLuggage(CarryOn.createDefault(1));
        trip.addLuggage(CheckedBag.createDefault(1));
        shirt = new PackableItem("Shirt", "Clothing", 0.25, 1.0, 0, EnumSet.noneOf(ItemTag.class));
        trip.addUnpackedItem(shirt);
    }

    @Test
    void moveItemPutsItemInTargetBagOnly() {
        trip.moveItem(shirt.getId(), "carryon-1");

        assertTrue(trip.getUnpackedItems().isEmpty());
        assertTrue(trip.findLuggageById("carryon-1").orElseThrow().findItemById(shirt.getId()).isPresent());

        trip.moveItem(shirt.getId(), Trip.UNPACKED_ID);
        assertEquals(1, trip.getUnpackedItems().size());
    }

    @Test
    void moveToUnknownBagFailsWithoutLosingTheItem() {
        assertThrows(IllegalArgumentException.class, () -> trip.moveItem(shirt.getId(), "no-such-bag"));
        assertTrue(trip.findItem(shirt.getId()).isPresent(), "The item must still be in the trip.");
    }

    @Test
    void duplicateBagIdsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> trip.addLuggage(CarryOn.createDefault(1)));
    }

    @Test
    void newBagsTakeTheSmallestFreeNumber() {
        assertEquals("carryon-2", trip.addNewLuggage("CARRY_ON").getId());
        assertEquals("carryon-3", trip.addNewLuggage("CARRY_ON").getId());
        trip.removeLuggage("carryon-2");
        assertEquals("carryon-2", trip.addNewLuggage("CARRY_ON").getId());
        assertTrue(trip.exceedsBaggageAllowance(), "Premium includes one carry-on.");
    }

    @Test
    void tripDurationMustBeWithinLimits() {
        Destination d = trip.getDestination();
        AirlinePolicy p = trip.getAirlinePolicy();
        assertThrows(IllegalArgumentException.class, () -> new Trip(d, Season.SPRING, TripPurpose.TOURISM, 0, p));
        assertThrows(IllegalArgumentException.class, () -> new Trip(d, Season.SPRING, TripPurpose.TOURISM, 61, p));
    }

    @Test
    void eachBagTypeChoosesItsOwnAllowance() {
        AirlinePolicy premium = new PremiumAirlinePolicy();
        assertEquals(10.0, PersonalItem.createDefault(1).getAllowance(premium).getMaxWeightKg());
        assertEquals(14.0, CarryOn.createDefault(1).getAllowance(premium).getMaxWeightKg());
        assertEquals(1, CheckedBag.createDefault(1).getAllowance(premium).getMaxCount());
        assertEquals(2, CheckedBag.createDefault(1).getAllowance(new TranspacificAirlinePolicy()).getMaxCount());
    }

    @Test
    void airlinePolicyFactorySharesOnePolicyObjectPerTier() {
        AirlinePolicy first = AirlinePolicyFactory.fromCode("budget");
        AirlinePolicy second = AirlinePolicyFactory.fromCode("BUDGET");

        assertSame(first, second, "Flyweight: the same tier must return the same shared object.");
        assertSame(AirlinePolicyFactory.fromCode(null), AirlinePolicyFactory.fromCode("NORMAL"));
        assertSame(AirlinePolicyFactory.fromCode("NORMAL"), AirlinePolicyFactory.fromCode("STANDARD"), "Old name still works.");
        assertEquals(4, AirlinePolicyFactory.getAllTiers().size());
    }

    @Test
    void factoriesReturnTheRightConcreteClasses() {
        assertEquals("BUDGET", AirlinePolicyFactory.fromCode("budget").getTierCode());
        assertThrows(IllegalArgumentException.class, () -> AirlinePolicyFactory.fromCode("FIRST"));
        assertInstanceOf(BusinessPackingStrategy.class, PackingStrategyFactory.forPurpose(TripPurpose.BUSINESS));
        assertInstanceOf(OutdoorPackingStrategy.class, PackingStrategyFactory.forPurpose(TripPurpose.OUTDOOR));
    }

    @Test
    void itemFactoryPicksTheSubclassFromTheItemType() {
        PackableItem bank = PackableItemFactory.create("BATTERY", "Power Bank", "Tech", 0.4, 0.5, 0, 20000, Set.of());
        assertInstanceOf(BatteryItem.class, bank);
        assertTrue(bank.hasTag(ItemTag.LITHIUM_BATTERY));
        assertEquals(20000, bank.getBatteryMah());

        assertInstanceOf(LiquidItem.class, PackableItemFactory.create("LIQUID", "Shampoo", "Toiletries", 0.3, 0.3, 150, 0, Set.of()));
        assertTrue(PackableItemFactory.create("FOOD", "Jerky", null, 0.2, 0.4, 0, 0, Set.of()).hasTag(ItemTag.PROHIBITED_FOOD));
        // A plain item has no battery to resize
        assertThrows(IllegalArgumentException.class, () -> shirt.setBatteryMah(1000));
    }

    @Test
    void itemTemplateMatchesSeasonAndPurposeAndScalesByDays() {
        ItemTemplate socks = new ItemTemplate("socks", "Socks (per day)", "Clothing", 0.05, 0.2, 0, 0,
                List.of(), List.of("ALL"), List.of("TOURISM"), true);

        assertTrue(socks.matches(Season.WINTER, TripPurpose.TOURISM));
        assertFalse(socks.matches(Season.WINTER, TripPurpose.BUSINESS));

        PackableItem packed = socks.toPackableItem(4);
        assertEquals("Socks x4", packed.getName());
        assertEquals(0.8, packed.getVolumeL());
    }
}
