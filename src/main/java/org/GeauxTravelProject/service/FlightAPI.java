package org.GeauxTravelProject.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import serpapi.SerpApi;
import serpapi.SerpApiException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

    @Service
    public class FlightAPI {

        private static final String API_KEY = System.getenv("SERPAPI_KEY");

        public final class TripHolder {
            private static final ThreadLocal<String> AIRPORT = new ThreadLocal<>();

            private TripHolder() {}

            public static void setAirport(String airport) {
                AIRPORT.set(airport);
            }

            public static String getAirport() {
                return AIRPORT.get();
            }

            public static void clear() {
                AIRPORT.remove();
            }
        }

        private static String normalizeMetroAirport(String code) {
            if (code == null) return "";
            return switch (code.toUpperCase()) {
                case "EWR", "JFK", "LGA" -> "NYC";
                case "ORD", "MDW" -> "CHI";
                case "LAX", "BUR", "SNA", "ONT" -> "LAX";
                case "IAD", "DCA", "BWI" -> "WAS";
                case "DFW", "DAL" -> "DFW";
                case "IAH", "HOU" -> "HOU";
                default -> code.toUpperCase();
            };
        }

        /**
         * Generates a JsonObject of different outbound and return dates with different prices
         * @param destination_airport closest airport generated from the lat and lngs given
         * @param departure_airport provided home airport from user
         * @return JsonObject data
         */
        public static JsonObject bestFlightPrices(String destination_airport, String departure_airport) {
            destination_airport = destination_airport.toUpperCase();
            departure_airport = departure_airport.toUpperCase();

            Map<String, String> auth = new HashMap<>();
            auth.put("api_key", API_KEY);
            auth.put("engine", "google_flights_calendar");

            SerpApi client = new SerpApi(auth);
            Map<String, String> params = new HashMap<>();

            params.put("departure_id", departure_airport);
            params.put("arrival_id", destination_airport);
            params.put("currency", "USD");
            params.put("type", "1");

            JsonObject data = null;

            try {
                data = client.search(params);
            } catch (SerpApiException e) {
                throw new RuntimeException(e);
            }

            //use for testing - can delete later
            //Gson gson = new GsonBuilder().setPrettyPrinting().create();
            //System.out.println(gson.toJson(data));

            //Ruby take this info, find the best priced flight and return the
            // dates so generateFlight, PlaceRandomizer, and getSixteenDayForecast can use it
            return data;
        }


        public static Map<String, String> generateFlight(
                String departure_airport,
                String outbound_date,
                String return_date,
                double lat,
                double lng) {

            String destination_airport = TripHolder.getAirport();
            if (destination_airport == null || destination_airport.isBlank()) {
                findNearestAirport(lat, lng);
                destination_airport = TripHolder.getAirport();
            }

            departure_airport = departure_airport.toUpperCase();

            Map<String, String> outboundMap = processFlightINFO(departure_airport, outbound_date, return_date, null);

            if (outboundMap.isEmpty() || outboundMap.containsKey("error")) {
                String failedAirport = destination_airport.toUpperCase();
                System.out.println("🔄 First airport (" + failedAirport + ") returned no flights. Looking for next closest airport...");

                findNearestAirport(lat, lng, java.util.Set.of(failedAirport));
                String fallbackAirport = TripHolder.getAirport();

                if (fallbackAirport != null && !fallbackAirport.isBlank()
                        && !fallbackAirport.equalsIgnoreCase(failedAirport)) {
                    System.out.println("Retrying flight search with fallback airport: " + fallbackAirport);
                    outboundMap = processFlightINFO(departure_airport, outbound_date, return_date, null);
                }
            }

            if (outboundMap.isEmpty() || outboundMap.containsKey("error")) {
                return outboundMap.isEmpty()
                        ? Map.of("error", "No flights found for this route and dates")
                        : outboundMap;
            }

            String departure_token = outboundMap.get("departure_token");
            if (departure_token == null || departure_token.isBlank()) {
                return Map.of("error", "No departure token returned for return flight");
            }

            Map<String, String> returnMap = processFlightINFO(departure_airport, outbound_date, return_date, departure_token);
            if (returnMap.isEmpty() || returnMap.containsKey("error")) {
                return returnMap.isEmpty()
                        ? Map.of("error", "No return flights found")
                        : returnMap;
            }

            Map<String, String> allFlightData = new HashMap<>();
            outboundMap.forEach((key, value) -> allFlightData.put("outbound_" + key, value));
            returnMap.forEach((key, value) -> allFlightData.put("return_" + key, value));

            return allFlightData;
        }





        /**
             * Generates about 3-4 separate flight info using the given parameters. It loops through all the different flight
             * objects saves it to a reference of 'FlightQueury', which is then stored in a map. Must use a key to access
             * the separate instances inside the map which can then be used like a normal instance.
             *
             * @param departure_airport, type, outbound_date, return_date
             * @return all_flight_data
             */
        public static Map<String, String> processFlightINFO(String departure_airport, String outbound_date, String return_date, String departureToken)  {
            String destination_airport = TripHolder.getAirport();
            departure_airport = departure_airport.toUpperCase();

            Map<String, String> flight_data = new HashMap<>();

            //API stuff - feeding it the parameters
            Map<String, String> auth = new HashMap<>();
            auth.put("api_key", API_KEY);
            SerpApi client = new SerpApi(auth);
            Map<String, String> params = new HashMap<>();
            params.put("engine", "google_flights");
            params.put("departure_id", departure_airport);
            params.put("arrival_id", destination_airport);
            params.put("type", "1");
            params.put("currency", "USD");
            params.put("outbound_date", outbound_date);
            params.put("hl", "en");
            params.put("return_date", return_date);

            if (departureToken != null && !departureToken.isBlank()) {
                params.put("departure_token", departureToken);
            }

            JsonObject data = null;
            try {
                data = client.search(params);
            } catch (SerpApiException e) {
                throw new RuntimeException(e);
            }

            if (departureToken != null) {
                Gson gson = new GsonBuilder().setPrettyPrinting().create();
                System.out.println(gson.toJson(data));
            }

            System.out.println("\nFlight info used to generate flight\n" +destination_airport+ " "+departure_airport+ " "+outbound_date+ " "+return_date);

            JsonArray bestFlights = data.getAsJsonArray("best_flights");
            JsonArray otherFlights = data.getAsJsonArray("other_flights");


            //chooses Array best_flights unless empty, then chooses Array other_flights
            JsonArray flights = (bestFlights != null && !bestFlights.isEmpty()) ? bestFlights : otherFlights;


            if (flights == null || flights.isEmpty()) {
                System.out.println(" No flights found. Raw SerpApi response: " + data);
                return Map.of("error", "No flights found for this route and dates");
            }

            //GOOD - this returns the FIRST flight: info {}
            //int count = flights.size();//idk
            JsonObject firstFlight = flights.get(0).getAsJsonObject();

            //This puts us at the flights array []
            JsonArray nested_firstFlights = firstFlight.getAsJsonArray("flights");
            //Gson gson = new GsonBuilder().setPrettyPrinting().create();
            //System.out.println(gson.toJson(firstFlight));

                for (int j = 0; j < nested_firstFlights.size(); j++) {
                    //This puts us IN the flights array - really object {}
                    JsonObject nested_nested_firstFlights = nested_firstFlights.get(j).getAsJsonObject();

                    //This puts us In the departure airport field
                    String departure_details = flight_details("departure_airport", nested_nested_firstFlights);
                    String departure = "departure_details" + j;
                    flight_data.put(departure, departure_details);

                    //This puts us In the arrival airport field
                    String arrival_details = flight_details("arrival_airport", nested_nested_firstFlights);
                    String arrival =  "arrival_details" + j;
                    flight_data.put(arrival, arrival_details);

                    String duration = nested_nested_firstFlights.has("duration") ? nested_nested_firstFlights.get("duration").getAsString() : "";
                    String airline = nested_nested_firstFlights.has("airline") ? nested_nested_firstFlights.get("airline").getAsString() : "N/A";
                    String travel_class = nested_nested_firstFlights.has("travel_class") ? nested_nested_firstFlights.get("travel_class").getAsString() : "N/A";
                    String flight_number = nested_nested_firstFlights.has("flight_number") ? nested_nested_firstFlights.get("flight_number").getAsString() : "N/A";
                    boolean flight_overnight = nested_nested_firstFlights.has("overnight") && nested_nested_firstFlights.get("overnight").getAsBoolean();

                    flight_data.put("duration" + j, duration);
                    flight_data.put("airline"+ j, airline);
                    flight_data.put("travel_class" +j, travel_class);
                    flight_data.put("flight_number" +j, flight_number);
                    if (flight_overnight) { flight_data.put("flight overnight" +j, String.valueOf(flight_overnight)); }

                }

                JsonArray layovers = firstFlight.getAsJsonArray("layovers");
                //This puts us IN the layover array
                if (layovers != null && !layovers.isEmpty()) {
                    for (int j = 0; j < layovers.size(); j++) {
                        JsonObject items = layovers.get(j).getAsJsonObject();
                        int layover_duration = items.has("duration") ? items.get("duration").getAsInt() : 0;
                        String layover_name = items.has("name") ? items.get("name").getAsString() : "N/A";
                        String layover_id = items.has("id") ? items.get("id").getAsString() : "N/A";
                        boolean layover_overnight = items.has("overnight") && items.get("overnight").getAsBoolean();
                        String layover_details = "layover duration " +layover_duration + ", layover airport " + layover_name + ", airport code " + layover_id + ", overnight?"+ layover_overnight ;
                        flight_data.put("layover_details" +j, layover_details);
                    }
                }

                int price = firstFlight.has("price") ? firstFlight.get("price").getAsInt() : 0;
                int total_duration = firstFlight.has("total_duration") ? firstFlight.get("total_duration").getAsInt() : 0;
                flight_data.put("price", String.valueOf(price));
                flight_data.put("total_duration", String.valueOf(total_duration));

                String departure_token = firstFlight.has("departure_token") ? firstFlight.get("departure_token").getAsString() : "";
                flight_data.put("departure_token", departure_token);

            return flight_data;
        }

        public static String flight_details(String details, JsonObject flight_object) {

            JsonObject airport_temp = flight_object.getAsJsonObject(details);
            String airportName = airport_temp.has("name") ? airport_temp.get("name").getAsString() : "N/A";
            String airportCode = airport_temp.has("id") ? airport_temp.get("id").getAsString() : "N/A";
            String time = airport_temp.has("time") ? airport_temp.get("time").getAsString() : "N/A";

            return "airport name " + airportName + ", arrival code " + airportCode + ", time " + time + " |";
        }


        /**
         * finds the closest airport based on the given lat and long
         * @param latitude given latitude
         * @param longitude given longitude
         * @return calls bestFlightPrices if found a suitable airport; if not returns an empty jsonobject
         */
        // Original method (keeps existing callers working)
        public static JsonObject findNearestAirport(double latitude, double longitude) {
            return findNearestAirport(latitude, longitude, java.util.Set.of());
        }

        // Overloaded method that skips any airport codes in excludedAirports
        public static JsonObject findNearestAirport(double latitude, double longitude, java.util.Set<String> excludedAirports) {
            String leave = "MSY";
            int zoom = 14;
            String airport_name = null;
            JsonObject emptyJson = new JsonObject();

            while (zoom <= 50) {
                Map<String, String> auth = new HashMap<>();
                auth.put("api_key", API_KEY);
                auth.put("engine", "google_maps_autocomplete");

                SerpApi client = new SerpApi(auth);
                Map<String, String> parameter = new HashMap<>();

                String zoom2 = Integer.toString(zoom);
                String lat_long_coordinates = "@" + latitude + "," + longitude + "," + zoom2 + "z";

                parameter.put("q", "airport");
                parameter.put("ll", lat_long_coordinates);

                try {
                    JsonObject results = client.search(parameter);
                    var suggestions = results.get("suggestions");

                    if (suggestions == null || suggestions.isJsonNull()) {
                        zoom += 5;
                        continue;
                    }

                    JsonArray suggestions_lvl1 = suggestions.getAsJsonArray();
                    for (int i = 0; i < suggestions_lvl1.size(); i++) {
                        JsonObject airport_suggestion = suggestions_lvl1.get(i).getAsJsonObject();
                        airport_name = airport_suggestion.has("value") ? airport_suggestion.get("value").getAsString() : "N/A";

                        if (airport_name.equals("N/A")) {
                            continue;
                        }
                        if (airport_name.matches(".*\\([a-zA-Z]{3}\\)$")) {
                            int len = airport_name.length();
                            String airport_code = airport_name.substring(len - 4, len - 1).toUpperCase();

                            // Skip airports that already failed!
                            if (excludedAirports.contains(airport_code)) {
                                System.out.println("Skipping already-tried airport: " + airport_code);
                                continue;
                            }

                            System.out.println("\nfound a close airport to coordinates " + airport_name);
                            System.out.println("\nfound airport code " + airport_code);

                            TripHolder.setAirport(airport_code);

                            return bestFlightPrices(airport_code, leave);
                        }
                    }

                    // Zoom out if no valid non-excluded airport was found at this zoom level
                    zoom += 5;

                } catch (SerpApiException ex) {
                    System.out.println("Exception:");
                    System.out.println(ex.toString());
                    break;
                }
            }
            return emptyJson;
        }


    }

