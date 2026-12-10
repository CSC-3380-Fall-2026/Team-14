package org.GeauxTravelProject.controller;

import java.util.List;

/**
 * gets and sets the coordinates and home airport from the frontend
 */
public class CoordinateRequest {
    private double latitude;
    private double longitude;
    private String homeAirport;
    private String startDate;
    private String endDate;
    private String budget;
    private String travelers;
    private List<String> interests;
    private String pace;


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
    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }

    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }

    public String getBudget() { return budget; }
    public void setBudget(String budget) { this.budget = budget; }

    public String getTravelers() { return travelers; }
    public void setTravelers(String travelers) { this.travelers = travelers; }

    public List<String> getInterests() { return interests; }
    public void setInterests(List<String> interests) { this.interests = interests; }

    public String getPace() { return pace; }
    public void setPace(String pace) { this.pace = pace; }

}
