package org.GeauxTravelProject.service;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.LocalDate;

import static org.GeauxTravelProject.service.CheapestFlightDates.findCheapest;

@Service
public class CoordinateGroupCall {

    public String gatherAllData(double lat, double lng, String homeAirport,
                                String startDate,
                                String endDate,
                                String budget,
                                List<String> interests,
                                String pace,
                                String travelers) {

        Map<String, Object> collectedData = new HashMap<>();

        boolean hasPreferences = (startDate != null && !startDate.isBlank())
                || (budget != null && !budget.isBlank())
                || (interests != null && !interests.isEmpty());

        if (hasPreferences) {
            System.out.println("Depart: " + startDate);
            System.out.println("Return: " + endDate);
            System.out.println("Price: $" + budget);
            collectedData.put("flight", FlightAPI.generateFlight(homeAirport, startDate, endDate, lat, lng));//departure needs to be given by the user
            collectedData.put("places", PlacesQuery.generateDailyItinerary(lat, lng, LocalDate.parse(startDate),LocalDate.parse(endDate))); // change
        } else {
            //Run all functions at the same time using the incoming lat/long
            JsonObject data = FlightAPI.findNearestAirport(lat, lng);

            findCheapest(data).ifPresent(result -> {
                System.out.println("Depart: " + result.outboundDate());
                System.out.println("Return: " + result.returnDate());
                System.out.println("Price: $" + result.price());

                String outbound = String.valueOf(result.outboundDate());
                String returnDate = String.valueOf(result.returnDate());
                String price = String.valueOf(result.price());

                collectedData.put("flight", FlightAPI.generateFlight(homeAirport, outbound, returnDate, lat, lng));//departure needs to be given by the user
                collectedData.put("weather", WeatherQuery.getWeatherForecast(lat, lng)); //add param for outbound,return date
                collectedData.put("places", PlacesQuery.generateDailyItinerary(lat, lng, LocalDate.parse(outbound),LocalDate.parse(returnDate)));

            });
        }

        String jsonResponse = new Gson().toJson(collectedData);

        return jsonResponse;
    }
}
