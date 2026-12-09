package com.packwise;

import com.packwise.policy.AirlineLimitRule;
import com.packwise.policy.ComplianceFinding;
import com.packwise.policy.CustomsProhibitionRule;
import com.packwise.policy.SecurityRule;
import com.packwise.service.CapacityObserver;
import com.packwise.service.CatalogRepository;
import com.packwise.service.ComplianceObserver;
import com.packwise.service.DataRepository;
import com.packwise.service.LuggageRecommender;
import com.packwise.service.TravelTipsGenerator;
import com.packwise.service.TripSession;
import com.packwise.web.ApiController;
import com.packwise.web.ResponsePresenter;

import java.util.ArrayList;
import java.util.List;

/**
 * Wires the same objects Main wires, without starting a web server.
 */
final class TestFixture {
    final CatalogRepository catalog = new DataRepository();
    final TripSession session = new TripSession(catalog);
    final CapacityObserver capacityObserver = new CapacityObserver();
    final ComplianceObserver complianceObserver = new ComplianceObserver(List.of(
            new AirlineLimitRule(), new SecurityRule(), new CustomsProhibitionRule()));
    final LuggageRecommender luggageRecommender = new LuggageRecommender();
    final TravelTipsGenerator tipsGenerator = new TravelTipsGenerator();
    final ApiController controller;

    TestFixture() {
        session.registerObserver(capacityObserver);
        session.registerObserver(complianceObserver);
        session.registerObserver(luggageRecommender);
        session.registerObserver(tipsGenerator);
        ResponsePresenter presenter = new ResponsePresenter(
                session, catalog, List.of(capacityObserver, complianceObserver), luggageRecommender, tipsGenerator);
        controller = new ApiController(session, presenter);
    }

    List<ComplianceFinding> allFindings() {
        List<ComplianceFinding> all = new ArrayList<>(capacityObserver.getLatestFindings());
        all.addAll(complianceObserver.getLatestFindings());
        return all;
    }
}
