package org.GeauxTravelProject.controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.GeauxTravelProject.service.PlacesQuery;
import org.GeauxTravelProject.service.TripPreferences;
import org.GeauxTravelProject.service.TripPreferencesValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/itinerary")
public class TripPreferencesController {

    private static final Logger logger =
        LoggerFactory.getLogger(TripPreferencesController.class);

    private final Gson gson = new Gson();

    @PostMapping(
        value = "/preferences",
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> generateFromPreferences(
            @RequestBody String body) {

        TripPreferences preferences;
        double latitude;
        double longitude;

        try {
            JsonObject input = JsonParser.parseString(body).getAsJsonObject();

            latitude = input.get("latitude").getAsDouble();
            longitude = input.get("longitude").getAsDouble();

            if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90
                    || !Double.isFinite(longitude)
                    || longitude < -180 || longitude > 180) {
                return error(400, "Choose a valid destination.");
            }

            // React currently sends budget and travelers as text.
            int travelers = input.get("travelers")
                .getAsBigDecimal().intValueExact();
            input.addProperty("travelers", travelers);

            // Match React's budget field to the Java field name.
            input.add("budgetPerTraveler", input.get("budget"));

            preferences = gson.fromJson(input, TripPreferences.class);
        } catch (RuntimeException exception) {
            return error(400,
                "Check the destination, budget, and whole-number traveler count.");
        }

        List<String> errors =
            TripPreferencesValidator.validate(preferences);

        if (!errors.isEmpty()) {
            return error(400, String.join(" ", errors));
        }

        LocalDate startDate = LocalDate.parse(preferences.getStartDate());
        LocalDate endDate = LocalDate.parse(preferences.getEndDate());

        long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;

        if (days > 30) {
            return error(400, "Trip cannot exceed 30 days.");
        }

        if (preferences.getNotes() != null
                && preferences.getNotes().length() > 2000) {
            return error(400, "Notes cannot exceed 2,000 characters.");
        }

        try {
            JsonObject places = PlacesQuery.generateDailyItinerary(
                latitude, longitude, startDate, endDate, preferences
            );

            if (places == null || !places.has("days")
                    || !places.get("days").isJsonArray()
                    || places.getAsJsonArray("days").size() == 0) {
                return error(502,
                    "No itinerary was returned. Please try another destination.");
            }

            JsonObject result = new JsonObject();
            result.add("places", places);
            result.add("flight", new JsonObject());

            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(gson.toJson(result));
        } catch (RuntimeException exception) {
            logger.error("Trip preferences itinerary generation failed", exception);

            return error(502,
                "The places service could not generate your itinerary. "
                + "Check the Java terminal for details.");
        }
    }

    private ResponseEntity<String> error(int status, String message) {
        return ResponseEntity.status(status)
            .contentType(MediaType.APPLICATION_JSON)
            .body(gson.toJson(Map.of("error", message)));
    }
}