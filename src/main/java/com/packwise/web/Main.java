package com.packwise.web;

import com.packwise.model.ItemTag;
import com.packwise.model.Luggage;
import com.packwise.model.Season;
import com.packwise.model.Trip;
import com.packwise.model.TripPurpose;
import com.packwise.policy.AirlineLimitRule;
import com.packwise.policy.AirlinePolicy;
import com.packwise.policy.AirlinePolicyFactory;
import com.packwise.service.DataRepository;
import com.packwise.service.TripSession;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Application entry point. Starts a lightweight local Javalin server on http://localhost:8080
 * that serves the HTML/CSS/JS GUI and exposes JSON endpoints backed by PackWise OOP services.
 */
public class Main {

    public static void main(String[] args) {
        DataRepository repository = new DataRepository();
        TripSession session = new TripSession(repository);

        int port = 8080;
        Javalin app = Javalin.create(config -> {
            config.staticFiles.add("/public", Location.CLASSPATH);
        });

        app.exception(IllegalArgumentException.class, (e, ctx) -> {
            ctx.status(400).json(Map.of("error", e.getMessage()));
        });

        app.get("/api/catalog", ctx -> {
            Map<String, Object> catalog = new LinkedHashMap<>();
            catalog.put("destinations", repository.getDestinations());
            catalog.put("airlineTiers", AirlinePolicyFactory.getAllTiers());
            catalog.put("seasons", Season.values());
            catalog.put("purposes", TripPurpose.values());
            catalog.put("tags", ItemTag.values());
            ctx.json(catalog);
        });

        app.get("/api/state", ctx -> ctx.json(buildStatePayload(session)));

        app.post("/api/trip", ctx -> {
            CreateTripRequest req = ctx.bodyAsClass(CreateTripRequest.class);
            session.createTrip(
                    req.destinationCode,
                    Season.valueOf(req.season.toUpperCase()),
                    TripPurpose.valueOf(req.purpose.toUpperCase()),
                    req.durationDays,
                    req.airlineTier
            );
            ctx.json(buildStatePayload(session));
        });

        app.post("/api/items", ctx -> {
            AddItemRequest req = ctx.bodyAsClass(AddItemRequest.class);
            Set<ItemTag> tags = EnumSet.noneOf(ItemTag.class);
            if (req.tags != null) {
                for (String t : req.tags) {
                    if (t != null && !t.isBlank()) {
                        tags.add(ItemTag.valueOf(t.trim().toUpperCase()));
                    }
                }
            }
            session.addCustomItem(req.itemType, req.name, req.category, req.weightKg, req.volumeL,
                    req.liquidMl, req.batteryMah, tags, req.targetBagId);
            ctx.json(buildStatePayload(session));
        });

        app.put("/api/items/{id}", ctx -> {
            String itemId = ctx.pathParam("id");
            UpdateItemRequest req = ctx.bodyAsClass(UpdateItemRequest.class);
            session.updateItemSizing(itemId, req.weightKg, req.volumeL, req.liquidMl, req.batteryMah);
            ctx.json(buildStatePayload(session));
        });

        app.delete("/api/items/{id}", ctx -> {
            String itemId = ctx.pathParam("id");
            session.removeItem(itemId);
            ctx.json(buildStatePayload(session));
        });

        app.post("/api/items/{id}/move", ctx -> {
            String itemId = ctx.pathParam("id");
            MoveItemRequest req = ctx.bodyAsClass(MoveItemRequest.class);
            session.moveItem(itemId, req.targetContainerId);
            ctx.json(buildStatePayload(session));
        });

        app.post("/api/luggage", ctx -> {
            AddLuggageRequest req = ctx.bodyAsClass(AddLuggageRequest.class);
            session.addExtraLuggage(req.category);
            ctx.json(buildStatePayload(session));
        });

        app.delete("/api/luggage/{id}", ctx -> {
            String luggageId = ctx.pathParam("id");
            session.removeLuggage(luggageId);
            ctx.json(buildStatePayload(session));
        });

        app.start(port);
        System.out.println("PackWise is running! Open http://localhost:" + port + " in your browser.");
    }

    private static Map<String, Object> buildStatePayload(TripSession session) {
        Trip trip = session.getCurrentTrip();
        AirlinePolicy policy = trip.getAirlinePolicy();

        Map<String, Object> tripDto = new LinkedHashMap<>();
        tripDto.put("destination", trip.getDestination());
        tripDto.put("season", trip.getSeason());
        tripDto.put("purpose", trip.getPurpose());
        tripDto.put("durationDays", trip.getDurationDays());
        tripDto.put("airlinePolicy", policy);
        tripDto.put("aboveAllowedAmount", AirlineLimitRule.isAboveAllowedAmount(trip));
        tripDto.put("totalItemsVolumeL", trip.getTotalItemsVolumeL());
        tripDto.put("totalItemsWeightKg", trip.getTotalItemsWeightKg());
        tripDto.put("unpackedItems", trip.getUnpackedItems());

        List<Map<String, Object>> bagsDto = new ArrayList<>();
        for (Luggage bag : trip.getLuggageContainers()) {
            Map<String, Object> b = new LinkedHashMap<>();
            b.put("id", bag.getId());
            b.put("name", bag.getName());
            b.put("category", bag.getCategory());
            b.put("cabinBag", bag.isCabinBag());
            b.put("dimensions", bag.getDimensions().formatted());
            b.put("maxCapacityL", bag.getMaxCapacityL());
            b.put("usedVolumeL", bag.getUsedVolumeL());
            b.put("fillPercentage", bag.getFillPercentage());
            b.put("capacityStatus", bag.getCapacityStatus());
            b.put("overflowing", bag.isOverflowing());
            b.put("emptyWeightKg", bag.getEmptyWeightKg());
            b.put("totalWeightKg", bag.getTotalWeightKg());
            b.put("airlineWeightLimitKg", switch (bag.getCategory()) {
                case "PERSONAL_ITEM" -> policy.getMaxPersonalItemWeightKg();
                case "CARRY_ON" -> policy.getMaxCarryOnWeightKg();
                default -> policy.getMaxCheckedWeightKg();
            });
            b.put("items", bag.getItems());
            bagsDto.add(b);
        }
        tripDto.put("luggageContainers", bagsDto);

        Map<String, Object> advisoryDto = new LinkedHashMap<>();
        advisoryDto.put("recommendedBagType", session.getTipsEngine().getRecommendedBagType());
        advisoryDto.put("recommendedFeatures", session.getTipsEngine().getRecommendedFeatures());
        advisoryDto.put("tips", session.getTipsEngine().getDynamicTips());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("trip", tripDto);
        payload.put("findings", session.getAllFindings());
        payload.put("advisory", advisoryDto);
        return payload;
    }

    public static class CreateTripRequest {
        public String destinationCode;
        public String season;
        public String purpose;
        public int durationDays;
        public String airlineTier;
    }

    public static class AddItemRequest {
        public String itemType;
        public String name;
        public String category;
        public double weightKg;
        public double volumeL;
        public int liquidMl;
        public int batteryMah;
        public List<String> tags;
        public String targetBagId;
    }

    public static class UpdateItemRequest {
        public double weightKg;
        public double volumeL;
        public Integer liquidMl;
        public Integer batteryMah;
    }

    public static class MoveItemRequest {
        public String targetContainerId;
    }

    public static class AddLuggageRequest {
        public String category;
    }
}
