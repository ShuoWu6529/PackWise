package com.packwise.web;

import com.packwise.model.Season;
import com.packwise.model.TripPurpose;
import com.packwise.policy.AirlineLimitRule;
import com.packwise.policy.CustomsProhibitionRule;
import com.packwise.policy.SecurityRule;
import com.packwise.service.CapacityObserver;
import com.packwise.service.CatalogRepository;
import com.packwise.service.ComplianceObserver;
import com.packwise.service.DataRepository;
import com.packwise.service.LuggageRecommender;
import com.packwise.service.TravelTipsGenerator;
import com.packwise.service.TripSession;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;

import java.util.List;

/**
 * Application entry point and composition root: creates every object, connects them,
 * and starts a local Javalin server on http://localhost:8080 that serves the PackWiseGUI page.
 */
public class Main {
    public static final int PORT = 8080;

    public static void main(String[] args) {
        CatalogRepository catalog = new DataRepository();
        TripSession session = new TripSession(catalog);

        CapacityObserver capacityObserver = new CapacityObserver();
        ComplianceObserver complianceObserver = new ComplianceObserver(List.of(
                new AirlineLimitRule(),
                new SecurityRule(),
                new CustomsProhibitionRule()
        ));
        LuggageRecommender luggageRecommender = new LuggageRecommender();
        TravelTipsGenerator tipsGenerator = new TravelTipsGenerator();
        session.registerObserver(capacityObserver);
        session.registerObserver(complianceObserver);
        session.registerObserver(luggageRecommender);
        session.registerObserver(tipsGenerator);

        // Open the page on a ready-made example trip
        session.createTrip("JP", Season.WINTER, TripPurpose.BUSINESS, 5, "STANDARD");

        ResponsePresenter presenter = new ResponsePresenter(
                session, catalog, List.of(capacityObserver, complianceObserver), luggageRecommender, tipsGenerator);
        ApiController controller = new ApiController(session, presenter);

        Javalin app = Javalin.create(config -> config.staticFiles.add("/public", Location.CLASSPATH));
        controller.registerRoutes(app);
        app.start(PORT);
        System.out.println("PackWise is running! Open http://localhost:" + PORT + " in your browser.");
    }
}
