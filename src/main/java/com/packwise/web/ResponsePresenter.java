package com.packwise.web;

import com.packwise.model.ItemTag;
import com.packwise.model.Season;
import com.packwise.model.Trip;
import com.packwise.model.TripPurpose;
import com.packwise.policy.AirlinePolicyFactory;
import com.packwise.policy.ComplianceFinding;
import com.packwise.service.CatalogRepository;
import com.packwise.service.FindingProvider;
import com.packwise.service.LuggageAdviceProvider;
import com.packwise.service.TipProvider;
import com.packwise.service.TripSession;
import com.packwise.web.dto.AdvisoryView;
import com.packwise.web.dto.CatalogResponse;
import com.packwise.web.dto.StateResponse;
import com.packwise.web.dto.TripView;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the read-only response objects the GUI receives. Its only job is turning domain
 * objects into views (Single Responsibility); it never changes the trip.
 * It only knows the provider interfaces, not the concrete observers (Dependency Inversion).
 */
public class ResponsePresenter {
    private final TripSession session;
    private final CatalogRepository catalog;
    private final List<FindingProvider> findingProviders;
    private final LuggageAdviceProvider luggageAdvice;
    private final TipProvider tipProvider;

    public ResponsePresenter(TripSession session, CatalogRepository catalog,
                             List<FindingProvider> findingProviders, LuggageAdviceProvider luggageAdvice,
                             TipProvider tipProvider) {
        this.session = session;
        this.catalog = catalog;
        this.findingProviders = new ArrayList<>(findingProviders);
        this.luggageAdvice = luggageAdvice;
        this.tipProvider = tipProvider;
    }

    public StateResponse presentState() {
        Trip trip = session.getCurrentTrip();
        if (trip == null) {
            throw new IllegalStateException("No trip has been created yet.");
        }
        return new StateResponse(TripView.from(trip), collectFindings(), AdvisoryView.from(luggageAdvice, tipProvider));
    }

    public CatalogResponse presentCatalog() {
        return new CatalogResponse(
                catalog.getDestinations(),
                AirlinePolicyFactory.getAllTiers(),
                List.of(Season.values()),
                List.of(TripPurpose.values()),
                List.of(ItemTag.values())
        );
    }

    private List<ComplianceFinding> collectFindings() {
        List<ComplianceFinding> all = new ArrayList<>();
        for (FindingProvider provider : findingProviders) {
            all.addAll(provider.getLatestFindings());
        }
        return all;
    }
}
