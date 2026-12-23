package com.kilnstead.makersweek.models;

/**
 * Represents a studio or venue row in the {@code venues} SQLite table.
 */
public class Venue {

    private final String venueId;
    private final String name;
    private final String zone;
    private final String description;
    private final String mapReference;
    private final Double latitude;
    private final Double longitude;
    private final String openHours;
    private final String guideAssetPath;
    private final boolean accessible;
    private final boolean active;

    public Venue(
            String venueId,
            String name,
            String zone,
            String description,
            String mapReference,
            Double latitude,
            Double longitude,
            String openHours,
            String guideAssetPath,
            boolean accessible,
            boolean active
    ) {
        this.venueId = venueId;
        this.name = name;
        this.zone = zone;
        this.description = description != null ? description : "";
        this.mapReference = mapReference != null ? mapReference : "";
        this.latitude = latitude;
        this.longitude = longitude;
        this.openHours = openHours != null ? openHours : "";
        this.guideAssetPath = guideAssetPath;
        this.accessible = accessible;
        this.active = active;
    }

    public String getVenueId() {
        return venueId;
    }

    public String getName() {
        return name;
    }

    public String getZone() {
        return zone;
    }

    public String getDescription() {
        return description;
    }

    public String getMapReference() {
        return mapReference;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public String getOpenHours() {
        return openHours;
    }

    public String getGuideAssetPath() {
        return guideAssetPath;
    }

    public boolean isAccessible() {
        return accessible;
    }

    public boolean isActive() {
        return active;
    }

    public boolean hasCoordinates() {
        return latitude != null && longitude != null;
    }
}

