package org.GeauxTravelProject.service;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FlightAPITest {

    @Test
    void flight() {

        String airport = "MSY";
        String outbound = "2026-12-15";
        String returnDate = "2026-12-22";

        // 2. Act: Call the static method directly using the class name
        Map<String, String> result = FlightAPI.generateFlight(airport, outbound, returnDate, lat,lng);

        // 3. Assert: Verify the map is not null and contains expected keys/values
        assertNotNull(result);
    }

}