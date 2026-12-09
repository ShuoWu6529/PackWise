package com.packwise.web;

import com.packwise.model.Season;
import com.packwise.model.TripPurpose;
import com.packwise.persistence.JsonFileTripStore;
import com.packwise.persistence.TripAutoSaver;
import com.packwise.persistence.TripSnapshot;
import com.packwise.persistence.TripStore;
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

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Application entry point and composition root: creates every object, connects them,
 * and starts a local Javalin server on http://localhost:8080 that serves the PackWiseGUI page.
 * The trip is saved to a local JSON file after every change and reopened on the next start.
 */
public class Main {
    public static final int PORT = 8080;
    /** Set -Dpackwise.dataFile=/some/path.json to save the trip somewhere else. */
    public static final String DATA_FILE_PROPERTY = "packwise.dataFile";

    public static void main(String[] args) {
        Path dataFile = dataFile();
        ApiController controller = buildApplication(dataFile);

        Javalin app = Javalin.create(config -> config.staticFiles.add("/public", Location.CLASSPATH));
        controller.registerRoutes(app);
        app.start(PORT);
        System.out.println("PackWise is running! Open http://localhost:" + PORT + " in your browser.");
        System.out.println("Your trip is saved to " + dataFile);
    }

    /** Creates and connects all application objects, reopening the trip saved in dataFile if there is one. */
    public static ApiController buildApplication(Path dataFile) {
        CatalogRepository catalog = new DataRepository();
        TripStore tripStore = new JsonFileTripStore(dataFile);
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
        session.registerObserver(new TripAutoSaver(tripStore));

        openSavedOrDefaultTrip(session, catalog, tripStore);

        ResponsePresenter presenter = new ResponsePresenter(
                session, catalog, List.of(capacityObserver, complianceObserver), luggageRecommender, tipsGenerator);
        return new ApiController(session, presenter);
    }

    private static void openSavedOrDefaultTrip(TripSession session, CatalogRepository catalog, TripStore tripStore) {
        try {
            Optional<TripSnapshot> saved = tripStore.load();
            if (saved.isPresent()) {
                session.openTrip(saved.get().toTrip(catalog));
                System.out.println("PackWise: reopened your saved trip.");
                return;
            }
        } catch (RuntimeException e) {
            System.err.println("PackWise: could not reopen the saved trip (" + e.getMessage() + "). Starting a new one.");
        }
        // First run (or unreadable save): open a ready-made example trip
        session.createTrip("JP", Season.WINTER, TripPurpose.BUSINESS, 5, "STANDARD");
    }

    private static Path dataFile() {
        String custom = System.getProperty(DATA_FILE_PROPERTY);
        if (custom != null && !custom.isBlank()) {
            return Path.of(custom);
        }
        return Path.of(System.getProperty("user.home"), ".packwise", "trip.json");
    }
}
