package com.packwise.web;

import com.packwise.service.TripSession;
import com.packwise.web.dto.AddItemRequest;
import com.packwise.web.dto.AddLuggageRequest;
import com.packwise.web.dto.CatalogResponse;
import com.packwise.web.dto.CreateTripRequest;
import com.packwise.web.dto.ErrorResponse;
import com.packwise.web.dto.MoveItemRequest;
import com.packwise.web.dto.StateResponse;
import com.packwise.web.dto.UpdateItemRequest;
import io.javalin.Javalin;

/**
 * Server-side boundary object. Each public method handles one request from the PackWiseGUI
 * and maps it to one call on TripSession, then returns the fresh state.
 * Only registerRoutes() knows about HTTP; the other methods are plain Java and easy to test.
 */
public class ApiController {
    private final TripSession session;
    private final ResponsePresenter presenter;

    public ApiController(TripSession session, ResponsePresenter presenter) {
        this.session = session;
        this.presenter = presenter;
    }

    public void registerRoutes(Javalin app) {
        app.get("/api/catalog", ctx -> ctx.json(getCatalog()));
        app.get("/api/state", ctx -> ctx.json(getState()));
        app.post("/api/trip", ctx -> ctx.json(createTrip(ctx.bodyAsClass(CreateTripRequest.class))));
        app.post("/api/items", ctx -> ctx.json(addItem(ctx.bodyAsClass(AddItemRequest.class))));
        app.put("/api/items/{id}", ctx ->
                ctx.json(updateItem(ctx.pathParam("id"), ctx.bodyAsClass(UpdateItemRequest.class))));
        app.delete("/api/items/{id}", ctx -> ctx.json(deleteItem(ctx.pathParam("id"))));
        app.post("/api/items/{id}/move", ctx ->
                ctx.json(moveItem(ctx.pathParam("id"), ctx.bodyAsClass(MoveItemRequest.class))));
        app.post("/api/luggage", ctx -> ctx.json(addLuggage(ctx.bodyAsClass(AddLuggageRequest.class))));
        app.delete("/api/luggage/{id}", ctx -> ctx.json(removeLuggage(ctx.pathParam("id"))));

        app.exception(IllegalArgumentException.class, (e, ctx) ->
                ctx.status(400).json(new ErrorResponse(e.getMessage())));
        app.exception(IllegalStateException.class, (e, ctx) ->
                ctx.status(409).json(new ErrorResponse(e.getMessage())));
    }

    public CatalogResponse getCatalog() {
        return presenter.presentCatalog();
    }

    public StateResponse getState() {
        return presenter.presentState();
    }

    public StateResponse createTrip(CreateTripRequest req) {
        session.createTrip(req.destinationCode(), req.toSeason(), req.toPurpose(),
                req.durationDays(), req.airlineTier());
        return presenter.presentState();
    }

    public StateResponse addItem(AddItemRequest req) {
        session.addCustomItem(req.itemType(), req.name(), req.category(), req.weightKg(), req.volumeL(),
                req.liquidMl(), req.batteryMah(), req.toItemTags(), req.targetBagId());
        return presenter.presentState();
    }

    public StateResponse updateItem(String itemId, UpdateItemRequest req) {
        session.updateItemSizing(itemId, req.weightKg(), req.volumeL(), req.liquidMl(), req.batteryMah());
        return presenter.presentState();
    }

    public StateResponse deleteItem(String itemId) {
        session.removeItem(itemId);
        return presenter.presentState();
    }

    public StateResponse moveItem(String itemId, MoveItemRequest req) {
        session.moveItem(itemId, req.targetContainerId());
        return presenter.presentState();
    }

    public StateResponse addLuggage(AddLuggageRequest req) {
        session.addExtraLuggage(req.category());
        return presenter.presentState();
    }

    public StateResponse removeLuggage(String luggageId) {
        session.removeLuggage(luggageId);
        return presenter.presentState();
    }
}
