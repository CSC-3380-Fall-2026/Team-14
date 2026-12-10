package org.GeauxTravelProject.controller;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import org.GeauxTravelProject.service.TripPreferences;
import org.GeauxTravelProject.service.TripPreferencesValidator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/trip-preferences")
@CrossOrigin(origins = "http://localhost:5173")
public class TripPreferencesController {

    private final Gson gson = new Gson();

    @PostMapping(consumes = "application/json")
    public ResponseEntity<Map<String, Object>> submitPreferences(
            @RequestBody String body) {

        TripPreferences preferences;

        try {
            JsonElement json = JsonParser.parseString(body);

            if (!json.isJsonObject()) {
                return badRequest(List.of("Send trip preferences as a JSON object."));
            }

            JsonElement travelers = json.getAsJsonObject().get("travelers");

            // Check before converting to Integer so 1.5 cannot become 1.
            if (travelers != null && !travelers.isJsonNull()) {
                if (!travelers.isJsonPrimitive()
                        || !travelers.getAsJsonPrimitive().isNumber()) {
                    return badRequest(List.of("Travelers must be a whole number."));
                }

                try {
                    travelers.getAsBigDecimal().intValueExact();
                } catch (ArithmeticException exception) {
                    return badRequest(List.of(
                        "Travelers must be a whole number within Java's integer range."
                    ));
                }
            }

            preferences = gson.fromJson(json, TripPreferences.class);
        } catch (JsonParseException | NumberFormatException exception) {
            return badRequest(List.of("Check the JSON and the types of its fields."));
        }

        List<String> errors = TripPreferencesValidator.validate(preferences);

        if (!errors.isEmpty()) {
            return badRequest(errors);
        }

        return ResponseEntity.ok(Map.of("preferences", preferences));
    }

    private ResponseEntity<Map<String, Object>> badRequest(List<String> errors) {
        return ResponseEntity.badRequest().body(Map.of("errors", errors));
    }
}