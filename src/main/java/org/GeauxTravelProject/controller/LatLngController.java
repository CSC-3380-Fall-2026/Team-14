package org.GeauxTravelProject.controller;

//import org.GeauxTravelProject.service.PlacesQueury;
import org.GeauxTravelProject.service.CoordinateGroupCall;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/itinerary")//needs to be changed to the url of the map page ie. home page
@CrossOrigin(origins = "http://localhost:5173")

public class LatLngController {

    @Autowired
    private CoordinateGroupCall GroupDataCall;


    @PostMapping("/click") //when they click the button
    public ResponseEntity<String> receiveCoordinates(@RequestBody CoordinateRequest data) {
        //Grab coordinates sent from frontend
        double lat = data.getLatitude();
        double lng = data.getLongitude();
        String homeAirport = data.getHomeAirport();

        // validate the home airport if provided
        if (homeAirport != null && !homeAirport.isBlank()) {
            homeAirport = homeAirport.trim().toUpperCase(java.util.Locale.ROOT);
            
            if (!homeAirport.matches("[A-Z]{3}")) {
                return ResponseEntity.badRequest()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"Invalid home airport code\"}");
            }
        }
        //test if frontend received lat lng
        System.out.println("========================================");
        System.out.println("🚀 RECEIVED DATA FROM FRONTEND!");
        System.out.println("📍 Latitude:  " + lat);
        System.out.println("📍 Longitude: " + lng);
        System.out.println("✈️ Home Airport: " + homeAirport);
        System.out.println("📅 Dates:        " + data.getStartDate() + " to " + data.getEndDate());
        System.out.println("👥 Travelers:    " + data.getTravelers());
        System.out.println("🎯 Interests:    " + data.getInterests());
        System.out.println("🚶 Pace:         " + data.getPace());
        System.out.println("========================================\n");

        String result = GroupDataCall.gatherAllData(lat, lng, homeAirport, data.getStartDate(), data.getEndDate(),
                data.getBudget(), data.getInterests(), data.getPace(), data.getTravelers());

        //test if backend processed info
        System.out.println("📦 Service Result Map:\n " + result);
        System.out.println("========================================");

        //Send the answer back to the frontend
        return ResponseEntity.ok(result);

    }
}
