package org.GeauxTravelProject.controller;

/**
 * gets and sets the coordinates and home airport from the frontend
 */
public class CoordinateRequest {
    private double latitude;
    private double longitude;
    private String homeAirport;

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public String getHomeAirport() {
        return homeAirport;
    }

    public void setHomeAirport(String homeAirport) {
        this.homeAirport = homeAirport;
    }
}
