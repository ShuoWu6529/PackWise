package com.packwise.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Curated local destination profile with climate metadata and customs prohibitions.
 */
public class Destination {
    private String code;
    private String name;
    private List<Season> rainySeasons = new ArrayList<>();
    private List<Season> coldSeasons = new ArrayList<>();
    private List<ItemTag> prohibitedTags = new ArrayList<>();
    private String customsSummary;
    private String advisoryTip;

    public Destination() {
    }

    public Destination(String code, String name, List<Season> rainySeasons, List<Season> coldSeasons,
                       List<ItemTag> prohibitedTags, String customsSummary, String advisoryTip) {
        this.code = code;
        this.name = name;
        this.rainySeasons = rainySeasons != null ? new ArrayList<>(rainySeasons) : new ArrayList<>();
        this.coldSeasons = coldSeasons != null ? new ArrayList<>(coldSeasons) : new ArrayList<>();
        this.prohibitedTags = prohibitedTags != null ? new ArrayList<>(prohibitedTags) : new ArrayList<>();
        this.customsSummary = customsSummary;
        this.advisoryTip = advisoryTip;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public List<Season> getRainySeasons() {
        return Collections.unmodifiableList(rainySeasons);
    }

    public List<Season> getColdSeasons() {
        return Collections.unmodifiableList(coldSeasons);
    }

    public List<ItemTag> getProhibitedTags() {
        return Collections.unmodifiableList(prohibitedTags);
    }

    public String getCustomsSummary() {
        return customsSummary;
    }

    public String getAdvisoryTip() {
        return advisoryTip;
    }

    public boolean isRainyIn(Season season) {
        return rainySeasons.contains(season);
    }

    public boolean isColdIn(Season season) {
        return coldSeasons.contains(season);
    }

    public boolean prohibits(ItemTag tag) {
        return prohibitedTags.contains(tag);
    }
}
