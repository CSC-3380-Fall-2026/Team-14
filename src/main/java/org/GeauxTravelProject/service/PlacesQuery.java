package org.GeauxTravelProject.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import java.io.IOException;
import java.util.Random;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.springframework.stereotype.Service;

import org.GeauxTravelProject.service.TripPreferences;
import java.math.BigDecimal;
import java.math.RoundingMode;

// Randomized itinerary: restaurant, activity, and hotel
@Service
public class PlacesQuery {
    private static final String BASE_URL = "https://api.geoapify.com/v2/places"; // finds the places
    private static final int RADIUS_METERS = 10000; // searches around/within 10000 meters
    private static final int LIMIT = 100; // up to 100 places
    private static final int MAX_TRIP_DAYS = 30; // can't go past 30 trip days
    private static final BigDecimal HOTEL_SHARE = new BigDecimal("0.40");
    private static final BigDecimal LOW_HOTEL_BUDGET = new BigDecimal("100"); // selects affordable hotel
    private static final BigDecimal LOW_MEAL_BUDGET = new BigDecimal("15"); // selects afforable food places
    private static final BigDecimal LOW_ACTIVITY_BUDGET = new BigDecimal("20"); // selects afforable activities
    private static final BigDecimal FOOD_SHARE_OVERNIGHT = new BigDecimal("0.35");
    private static final BigDecimal FOOD_SHARE_DAY_TRIP = new BigDecimal("0.60");
    private static final int RESTAURANTS_PER_DAY = 3; // breakfast, lunch, and dinner suggestions
    private static final int ACTIVITIES_PER_DAY = 2; // up to 2 activities a day

    private static final String[] MEAL_TYPES = {
        "Breakfast", "Lunch", "Dinner"
    };

    // indoor activity categories
    private static final List<String> INDOOR_CATEGORIES = List.of("entertainment.museum","entertainment.cinema", "entertainment.bowling_alley",
    "entertainment.escape_game","entertainment.amusement_arcade");

    private static final HttpClient CLIENT = HttpClient.newHttpClient(); // connecting my program to Geoapify
    private static final Random RANDOM = new Random(); // random number generator

    public static String PlaceRandomizer(double latitude, double longitude) {
        String apiKey = System.getenv("GEOAPIFY_API_KEY"); // checking if Java can read my API
        if (apiKey == null || apiKey.isBlank()) { // checks if empty
            System.out.println("Missing API key");
            return null;
        } else {
            System.out.println("API key loaded");
        }

        // each category is to run on its own, so if one fails the others still run
        String restaurant = getRandomPickName("catering.restaurant", latitude, longitude, apiKey); // finds the restaurant
        String activity = getRandomPickName("tourism.attraction", latitude, longitude, apiKey); // finds the activity
        String hotel = getRandomPickName("accommodation.hotel", latitude, longitude, apiKey); // finds the hotel

        System.out.println("Restaurant: " + (restaurant != null ? restaurant : "nothing found"));
        System.out.println("Activity: " + (activity != null ? activity : "nothing found"));
        System.out.println("Hotel: " + (hotel != null ? hotel : "nothing found"));

        String result = " " + restaurant + " " + activity +" " + hotel;

        return result;
    }

    // Builds the Geoapify request URL for one category around one point
    public static String buildUrl(String category, double latitude, double longitude, String apiKey) {
        return BASE_URL
                + "?categories=" + category // which kind of place (restaurant, attraction, hotel)
                + "&filter=circle:" + longitude + "," + latitude + "," + RADIUS_METERS // longitude goes FIRST, then latitude
                + "&limit=" + LIMIT // up to 20 places
                + "&apiKey=" + apiKey; // adds the API key to the request URL
    }

    // Asks Geoapify for places and returns the list of places
    public static JsonArray fetchPlaces(String category, double latitude, double longitude, String apiKey)
            throws IOException, InterruptedException { // Throws an IOException if the request fails so the caller can handle it

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(buildUrl(category, latitude, longitude, apiKey)))
                .GET() // ask Geoapify to get the information
                .build();

        HttpResponse<String> response = CLIENT.send(
                request, HttpResponse.BodyHandlers.ofString()
        );
        System.out.println("Status (" + category + "): " + response.statusCode());

        if (response.statusCode() != 200) { // checks THIS request's response (not a different one)
            throw new IOException("Places search failed with status " + response.statusCode());
        }

        JsonObject searchResult = // reads my reply
                JsonParser.parseString(response.body()).getAsJsonObject();
                JsonArray features = searchResult.getAsJsonArray("features");

                return features;
    }

    // Fetches places safely and returns an empty list if the request fails
    private static JsonArray fetchPlacesSafely(String category, double latitude, double longitude, String apiKey) {
        try {
            JsonArray places = fetchPlaces( category, latitude, longitude, apiKey);

            return places != null ? places : new JsonArray();

        } catch (IOException e) {
            System.out.println("Error fetching " + category + ": " + e.getMessage());

            return new JsonArray();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException("Interrupted while fetching " + category, e);
        }
    }

    // Returns the place's name, or null if it doesn't have one
    public static String getPlaceName(JsonObject place) { // defines the method named getPlaceName
        if (place == null
                || !place.has("properties") // checks properties field exists
                || !place.get("properties").isJsonObject()) { // checks if properties contains an object
            return null;
        }

        JsonObject details = place.getAsJsonObject("properties"); // gets the name & address

        if (!details.has("name")) { // checks if the details includes a name
            return null;
        }
        if (details.get("name").isJsonNull()) { // checks if the field exists but has "no value"
            return null;
        }

        return details.get("name").getAsString(); // () is needed because getAsString is a method
    }

    // Picks one random place from the list, null if the list is empty
    public static JsonObject pickRandomPlace(JsonArray places) {
        if (places == null || places.size() == 0) { // empty list check
            return null;
        }
        JsonArray namedPlaces = new JsonArray(); // will hold only the places that have a name
        for (int i = 0; i < places.size(); i++) {
            JsonObject place = places.get(i).getAsJsonObject();
            if (getPlaceName(place) != null) { // keeps the place only if it has a name
                namedPlaces.add(place);
            }
        }

        if (namedPlaces.size() == 0) { // none of the places had a name
            return null;
        }

        int randomIndex = RANDOM.nextInt(namedPlaces.size());
        return namedPlaces.get(randomIndex).getAsJsonObject();
    }

    // Finds places for one category, picks a random one, and prints it
    public static String getRandomPickName(String category, double latitude, double longitude, String apiKey) {
        try {
            JsonArray places = fetchPlaces(category, latitude, longitude, apiKey);
            JsonObject selectedPlace = pickRandomPlace(places); // null if the list is empty
            return getPlaceName(selectedPlace); // null if no place or name
        } catch (IOException e) { // request failed
            System.out.println("Error (" + category + "): " + e.getMessage()); // shows why it failed
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    //picks random places without repeating them across days
    public static List<String> getRandomNames(JsonArray places, int count, Set<String> used) {
        List<String> available = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        if (places == null || count <= 0) {
            return new ArrayList<>();
        }

        // get places that haven't been picked yet
        for (int i = 0; i < places.size(); i++) {
            String name = getPlaceName(places.get(i).getAsJsonObject());

            if (name != null && !name.isBlank()
                && !used.contains(name) && seen.add(name)) {
            available.add(name);

            }
        }

        // mixes up the places
        Collections.shuffle(available, RANDOM);

         List<String> picked = new ArrayList<>();

        // picks up to the number of places needed
        for (String name : available) {
            if (picked.size() >= count) {
                break;
            }

            picked.add(name);
        }

        // remembers the places we picked
        used.addAll(picked);

        return picked;
    }

    // filters activities based on weather
    public static JsonArray filterActivitiesByWeather(JsonArray activities, DailyForecast forecast) {

        if (activities == null) {
            return new JsonArray();
        }

        // keeps all activities if weather is unavailable
        if (forecast == null || forecast.getCondition() == null) {
            return activities.deepCopy();
        }

        String condition = forecast.getCondition().toLowerCase(java.util.Locale.ROOT);

        // checks for bad weather
        boolean badWeather = condition.contains("rain")
                || condition.contains("snow")
                || condition.contains("storm")
                || condition.contains("drizzle")
                || condition.contains("shower")
                || condition.contains("sleet")
                || condition.contains("hail")
                || forecast.getHighTemperature() > 95
                || forecast.getLowTemperature() < 32;

        // keeps all activities during good weather
        if (!badWeather) {
            return activities.deepCopy();
        }

        JsonArray indoorActivities = new JsonArray();

        // checks each activity
        for (JsonElement element : activities) {

            if (!element.isJsonObject()) {
                continue;
            }

            JsonObject place = element.getAsJsonObject();

            // checks if categories exist
            if (!place.has("properties") || !place.get("properties").isJsonObject()) {
                continue;
            }

            JsonObject properties = place.getAsJsonObject("properties");

            if (!properties.has("categories") || !properties.get("categories").isJsonArray()) {
                continue;
            }

            JsonArray categories = properties.getAsJsonArray("categories");

            // checks for indoor categories
            for (JsonElement category : categories) {

                if (!category.isJsonPrimitive() || !category.getAsJsonPrimitive().isString()) {
                    continue;
                }

                String type = category.getAsString().toLowerCase(java.util.Locale.ROOT);

                boolean isIndoor = false;

                for (String indoor : INDOOR_CATEGORIES) {
                    if (type.equals(indoor) || type.startsWith(indoor + ".")) {
                        isIndoor = true;
                        break;
                    }
                }

                // adds indoor activity once
                if (isIndoor) {
                    indoorActivities.add(place.deepCopy());
                    break;
                }
            }
        }
        return indoorActivities;
    }


    // filters activities based on the user's interests
    public static JsonArray filterActivitiesByInterests(
        JsonArray activities, List<String> interests) {
            JsonArray filtered = new JsonArray();

        // returns an empty list if no activities exist
        if (activities == null) {
            return filtered;
        }

        // keeps all activities if no interests were selected
        if (interests == null || interests.isEmpty()) {
            return activities.deepCopy();
        }

        // checks each activity
        for (JsonElement element : activities) {
            if (!element.isJsonObject()) {
                continue;
            }

            JsonObject place = element.getAsJsonObject();

            if (!place.has("properties")
                    || !place.get("properties").isJsonObject()) {
                continue;
            }

            JsonObject properties = place.getAsJsonObject("properties");

            if (!properties.has("categories")
                    || !properties.get("categories").isJsonArray()) {
                continue;
            }

            JsonArray categories = properties.getAsJsonArray("categories");

            // compares the activity categories with selected interests
            boolean matchesInterest = false;

            for (JsonElement categoryElement : categories) {
                if (!categoryElement.isJsonPrimitive()
                        || !categoryElement.getAsJsonPrimitive().isString()) {
                    continue;
                }

                String category = categoryElement.getAsString()
                        .toLowerCase(java.util.Locale.ROOT);

                for (String interest : interests) {
                    if (interest == null) {
                        continue;
                    }

                    String selectedInterest = interest
                            .toLowerCase(java.util.Locale.ROOT);

                    if (selectedInterest.equals("art")
                            && (category.contains("museum")
                            || category.contains("gallery")
                            || category.contains("arts"))) {
                        matchesInterest = true;
                    }

                    if (selectedInterest.equals("outdoors")
                            && (category.contains("park")
                            || category.contains("nature")
                            || category.contains("hiking")
                            || category.contains("garden"))) {
                        matchesInterest = true;
                    }

                    if (selectedInterest.equals("history")
                            && (category.contains("historic")
                            || category.contains("heritage")
                            || category.contains("monument")
                            || category.contains("memorial"))) {
                        matchesInterest = true;
                    }

                    if (selectedInterest.equals("food")
                            && (category.contains("catering")
                            || category.contains("food"))) {
                        matchesInterest = true;
                    }
                }
            }

            // adds the activity if it matches an interest
            if (matchesInterest) {
                filtered.add(place.deepCopy());
            }
        }

        return filtered;
    }

    // finds potentially affordable activities
    public static JsonArray filterAffordableActivities(JsonArray activities) {
        JsonArray affordable = new JsonArray();

        if (activities == null) {
            return affordable;
        }

        for (JsonElement element : activities) {
            if (!element.isJsonObject()) continue;

            JsonObject place = element.getAsJsonObject();

            if (!place.has("properties")
                    || !place.get("properties").isJsonObject()) continue;

            JsonObject properties = place.getAsJsonObject("properties");

            if (!properties.has("categories")
                        || !properties.get("categories").isJsonArray()) continue;

            for (JsonElement category : properties.getAsJsonArray("categories")) {
                if (!category.isJsonPrimitive()
                     || !category.getAsJsonPrimitive().isString()) continue;

                String type = category.getAsString();

                if (type.startsWith("leisure.park")
                        || type.contains("monument")
                        || type.contains("memorial")) {
                    affordable.add(place);
                    break;
                }
            }
        }

            return affordable;
        }

    // sets the number of activities based on daily pace
    public static int getActivityCount(String pace) {
        if (pace == null) {
            return ACTIVITIES_PER_DAY;
        }

        switch (pace) {
            case "Relaxed":
                return 1;
            case "Standard":
                return 2;
            case "Active":
                return 3;
            default:
                return ACTIVITIES_PER_DAY;
        }
    }
    // sets activity times based on daily pace
    public static List<LocalDateTime> getActivityTimes(LocalDate date, int activityCount) {
        List<LocalDateTime> times = new ArrayList<>();

        if (activityCount == 1) {
            times.add(date.atTime(14, 0));
        } else {
            times.add(date.atTime(10, 30));
            times.add(date.atTime(14, 0));

            if (activityCount >= 3) {
                times.add(date.atTime(16, 0));
            }
        }

        return times;
    }

    // checks if a spending limit falls within the threshold
    private static boolean isLowBudget(JsonObject budget, String budgetKey, BigDecimal threshold) {
        if (budget == null
                || !budget.has(budgetKey)
                || budget.get(budgetKey).isJsonNull()) {
                return false;
            }

        return budget.get(budgetKey)
                .getAsBigDecimal()
                .compareTo(threshold) <= 0;
    }

    // calculates the trip budget
    public static JsonObject buildBudget(TripPreferences preferences, long tripDays) {

        if (preferences == null || tripDays <= 0
                || preferences.getBudgetPerTraveler() == null
                || preferences.getBudgetPerTraveler().signum() <= 0
                || preferences.getTravelers() == null
                || preferences.getTravelers() <= 0) {
            throw new IllegalArgumentException("Invalid budget preferences");
        }

        int travelers = preferences.getTravelers();
        long nights = tripDays - 1;

        BigDecimal totalBudget = preferences.getBudgetPerTraveler()
                .multiply(BigDecimal.valueOf(travelers))
                .setScale(2, RoundingMode.HALF_UP);

        // divides the budget
        BigDecimal hotelBudget = nights > 0
                ? totalBudget.multiply(HOTEL_SHARE)
                    .setScale(2, RoundingMode.DOWN)
                : BigDecimal.ZERO;

        BigDecimal foodBudget = totalBudget.multiply(
                nights > 0 ? FOOD_SHARE_OVERNIGHT : FOOD_SHARE_DAY_TRIP)
                .setScale(2, RoundingMode.DOWN);

        BigDecimal activityBudget = totalBudget
                .subtract(hotelBudget)
                .subtract(foodBudget);

        // calculates daily spending limits
        BigDecimal dailyBudget = totalBudget.divide(
                BigDecimal.valueOf(tripDays), 2, RoundingMode.DOWN);

        BigDecimal nightlyHotelBudget = nights > 0
                ? hotelBudget.divide(
                    BigDecimal.valueOf(nights), 2, RoundingMode.DOWN)
                : BigDecimal.ZERO;

        BigDecimal dailyFoodBudget = foodBudget.divide(
                BigDecimal.valueOf(tripDays), 2, RoundingMode.DOWN);

        BigDecimal mealBudgetPerTraveler = foodBudget.divide(
                BigDecimal.valueOf(tripDays * travelers * 3L),
                2, RoundingMode.DOWN);

        BigDecimal dailyActivityBudget = activityBudget.divide(
                BigDecimal.valueOf(tripDays), 2, RoundingMode.DOWN);

        // adjusts the budget based on daily pace
        int activitiesPerDay = getActivityCount(preferences.getPace());

        BigDecimal activityBudgetPerTraveler = activitiesPerDay > 0
                ? activityBudget.divide(
                    BigDecimal.valueOf(tripDays * travelers * activitiesPerDay),
                    2, RoundingMode.DOWN)
                : BigDecimal.ZERO;

        // stores the budget breakdown
        JsonObject budget = new JsonObject();

        budget.addProperty("totalBudget", totalBudget);
        budget.addProperty("hotelBudget", hotelBudget);
        budget.addProperty("foodBudget", foodBudget);
        budget.addProperty("activityBudget", activityBudget);
        budget.addProperty("currency", preferences.getCurrency());

        budget.addProperty("travelers", travelers);
        budget.addProperty("tripDays", tripDays);
        budget.addProperty("nights", nights);
        budget.addProperty("dailyBudget", dailyBudget);
        budget.addProperty("nightlyHotelBudget", nightlyHotelBudget);
        budget.addProperty("dailyFoodBudget", dailyFoodBudget);
        budget.addProperty("mealBudgetPerTraveler", mealBudgetPerTraveler);
        budget.addProperty("dailyActivityBudget", dailyActivityBudget);
        budget.addProperty("activityBudgetPerTraveler", activityBudgetPerTraveler);

        // explains the budget limitations
        budget.addProperty("pricingStatus", "Estimated spending limits");
        budget.addProperty("pricingNote", "Recommendations use affordability categories, not verified prices. " + "Hotel budget is for the group. " + "Flights and transportation are not included.");

        return budget;
    }

    // generates an itinerary using the default settings
    public static JsonObject generateDailyItinerary(double latitude, double longitude, LocalDate startDate, LocalDate endDate) {

        return generateDailyItinerary(latitude, longitude, startDate, endDate, null);
        }

    // generates an itinerary using the user's preferences
    public static JsonObject generateDailyItinerary(double latitude,double longitude, LocalDate startDate, LocalDate endDate, TripPreferences preferences) {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) { // checks if the dates are valid
            throw new IllegalArgumentException("Invalid trip dates");
        }

        long tripDays = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1; // counts how many days the trip is

        // stops trips longer than 30 days
        if (tripDays > MAX_TRIP_DAYS) {
            throw new IllegalArgumentException("Trip cannot exceed 30 days");
        }
        // gets my Geoapify API key
        String apiKey = System.getenv("GEOAPIFY_API_KEY");

        // checks if the API key is missing
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("Missing Geoapify API key");
        }
        // stores the itinerary and each day
        JsonObject itinerary = new JsonObject();
        JsonArray days = new JsonArray();

        // calculates the budget before selecting places
        JsonObject budget = null;

        if (preferences != null
             && preferences.getBudgetPerTraveler() != null) {
            budget = buildBudget(preferences, tripDays);
            itinerary.add("budget", budget);
        }

        // gets the weather forecast
        List<DailyForecast> forecast = new ArrayList<>();

        try {
            forecast = WeatherQuery.getSixteenDayForecastData(latitude, longitude);
        } catch (IllegalStateException e) {
            System.out.println("Weather unavailable: " + e.getMessage());
        }

        // finds breakfast places
        JsonArray breakfastPlaces = fetchPlacesSafely("catering.cafe", latitude, longitude, apiKey);

        // checks the meal budget per traveler
        boolean lowMealBudget = isLowBudget(budget, "mealBudgetPerTraveler", LOW_MEAL_BUDGET);

        // finds restaurants based on the budget
        JsonArray restaurants = fetchPlacesSafely(lowMealBudget ? "catering.fast_food" : "catering.restaurant",latitude, longitude, apiKey);

        // falls back to regular restaurants
        if (lowMealBudget && restaurants.isEmpty()) {
            restaurants = fetchPlacesSafely("catering.restaurant",latitude, longitude, apiKey);
        }

        // finds activities
        JsonArray activities = fetchPlacesSafely("tourism.attraction,entertainment.museum,entertainment,leisure.park,catering.restaurant",latitude, longitude, apiKey);

        // only recommends hotels for overnight trips
        if (tripDays > 1) {
            // checks the nightly hotel budget
                boolean lowHotelBudget = isLowBudget(budget, "nightlyHotelBudget", LOW_HOTEL_BUDGET);

                String hotel = null;

                // prioritizes affordable accommodations
                if (lowHotelBudget) {
                    JsonArray affordableHotels = fetchPlacesSafely("accommodation.motel,accommodation.hostel",latitude, longitude, apiKey);

                        hotel = getNameAt(getRandomNames(affordableHotels, 1, new HashSet<>()), 0);
                }

                 // uses regular hotels as a fallback
                if (hotel == null) {
                    JsonArray hotels = fetchPlacesSafely("accommodation.hotel",latitude, longitude, apiKey);

                    hotel = getNameAt(getRandomNames(hotels, 1, new HashSet<>()), 0);
                }

                itinerary.addProperty("hotel", hotel);
                itinerary.addProperty("hotelStatus",hotel != null ? "ok" : "unavailable");

                } else {
                    itinerary.addProperty("hotel", (String) null);
                    itinerary.addProperty("hotelStatus", "not_needed");
                }

        // filter breakfast candidates before generating the itinerary
        JsonArray breakfastPool = new JsonArray();

        for (JsonElement element : breakfastPlaces) {

            if (!element.isJsonObject()) {
                continue;
            }

            JsonObject place = element.getAsJsonObject();

            if (isBreakfastCandidate(place)) {
                breakfastPool.add(place);
            }
        }
        // keeps track of places already picked
        Set<String> usedRestaurants = new HashSet<>();
        Set<String> usedActivities = new HashSet<>();

        // goes through each day of the trip
        for (LocalDate date = startDate;
            !date.isAfter(endDate);
            date = date.plusDays(1)) {

            JsonObject day = new JsonObject();
            day.addProperty("date", date.toString());


        // sets meal times
        LocalDateTime breakfastTime = date.atTime(9, 0);
        LocalDateTime lunchTime = date.atTime(12, 30);
        LocalDateTime dinnerTime = date.atTime(18, 30);

        // picks restaurants that are open
        List<String> breakfast = getRandomNames(
                filterByOpeningHours(breakfastPool, breakfastTime), 1, usedRestaurants);

        List<String> lunch = getRandomNames(
                filterByOpeningHours(restaurants, lunchTime), 1, usedRestaurants);

        List<String> dinner = getRandomNames(
                filterByOpeningHours(restaurants, dinnerTime), 1, usedRestaurants);

        // puts each place with its meal
        JsonObject food = new JsonObject();

        food.addProperty("Breakfast", getNameAt(breakfast, 0));
        food.addProperty("Lunch", getNameAt(lunch, 0));
        food.addProperty("Dinner", getNameAt(dinner, 0));

        day.add("restaurants", food);

        // finds the weather for this date
        DailyForecast dailyWeather = null;

        for (DailyForecast forecastDay : forecast) {
            if (forecastDay.getDate().equals(date.toString())) {
                dailyWeather = forecastDay;
                break;
            }
        }

        // checks if weather is available
        if (dailyWeather == null) {
            day.addProperty("weatherStatus", "Forecast unavailable for this date");
        } else {
            day.addProperty("weatherStatus", "Forecast available");
            day.addProperty("weatherCondition", dailyWeather.getCondition());
        }


        // filters activities based on weather
        JsonArray weatherActivities = filterActivitiesByWeather(activities, dailyWeather);

        // gets the user's selected interests
        List<String> interests = preferences == null
                ? null : preferences.getInterests();

        // filters activities based on selected interests
        JsonArray suitableActivities = filterActivitiesByInterests(weatherActivities, interests);

        // gets the user's selected daily pace
        String pace = preferences == null ? null : preferences.getPace();
        int activityCount = getActivityCount(pace);

        // gets the scheduled activity times
        List<LocalDateTime> activityTimes = getActivityTimes(date, activityCount);

        JsonArray dailyActivities = new JsonArray();

        // checks the activity budget
        boolean lowActivityBudget = isLowBudget(budget, "activityBudgetPerTraveler", LOW_ACTIVITY_BUDGET);

        // picks an activity for each scheduled time
        for (LocalDateTime activityTime : activityTimes) {
            JsonArray openActivities = filterByOpeningHours(suitableActivities, activityTime);

            JsonArray preferred = lowActivityBudget
                    ? filterAffordableActivities(openActivities)
                    : openActivities;

            List<String> selected = getRandomNames(preferred, 1, usedActivities);

            // falls back to other activities if needed
            if (selected.isEmpty() && lowActivityBudget) {
                selected = getRandomNames(openActivities, 1, usedActivities);
            }

        if (!selected.isEmpty()) {
            JsonObject activity = new JsonObject();

            activity.addProperty("name", selected.get(0));
            activity.addProperty("time", activityTime.toLocalTime().format(DateTimeFormatter.ofPattern("h:mm a", Locale.US)));

            dailyActivities.add(activity);
        }
    }
        day.add("activities", dailyActivities);

        // warns when no suitable activities are found
        if (dailyActivities.size() == 0) {
            day.addProperty("activityWarning", "No suitable unused activities found for this day.");
        }
        days.add(day);
    }

    // notifying if no places were found
    if (breakfastPlaces.size() == 0 && restaurants.size() == 0 && activities.size() == 0) {
        itinerary.addProperty("warning", "No places found or searches failed for this location");
    }

    // returns the full itinerary
    itinerary.add("days", days);
    return itinerary;
}

    // gets a name from the list without going past its size
    private static String getNameAt(List<String> names, int index) {

        // checks if the spot exists
        if (index >= 0 && index < names.size()) {
            return names.get(index);
        }

        // returns null if there isn't a name at that spot
        return null;
}
    // checks whether a place is a reasonable breakfast candidate
    public static boolean isBreakfastCandidate(JsonObject place) {

        String name = getPlaceName(place);

        if (name == null || name.isBlank()) {
            return false;
        }

        JsonObject properties = place.getAsJsonObject("properties");

        if (!properties.has("categories")
                || !properties.get("categories").isJsonArray()) {
            return false;
        }

        JsonArray categories = properties.getAsJsonArray("categories");

        boolean coffeeShop = false;
        boolean foodService = false;

        for (JsonElement element : categories) {

            // skip null values and objects to avoid crashes
            if (!element.isJsonPrimitive()
                    || !element.getAsJsonPrimitive().isString()) {
                continue;
            }

            String category = element.getAsString();

            // exclude categories that aren't suitable for breakfast
            if (category.equals("catering.bar")
                    || category.startsWith("catering.bar.")
                    || category.equals("catering.pub")
                    || category.startsWith("catering.pub.")
                    || category.equals("catering.biergarten")
                    || category.startsWith("catering.biergarten.")
                    || category.equals("catering.ice_cream")
                    || category.startsWith("catering.ice_cream.")) {
                return false;
            }

            if (category.equals("catering.cafe.coffee_shop")) {
                coffeeShop = true;
            }

            if (category.equals("catering.restaurant")
                    || category.startsWith("catering.restaurant.")
                    || category.equals("catering.fast_food")
                    || category.startsWith("catering.fast_food.")) {
                foodService = true;
            }
        }

        return !(coffeeShop && !foodService);
    }

    // represents whether a place is open at a certain time
    public enum OpeningStatus {
        OPEN,
        CLOSED,
        UNKNOWN
    }


    // removes places that are closed at the visit time
    public static JsonArray filterByOpeningHours(JsonArray places, LocalDateTime visitTime) {
        JsonArray available = new JsonArray();

        if (places == null) {
            return available;
        }

        for (JsonElement element : places) {
            if (!element.isJsonObject()) {
                continue;
            }

            JsonObject place = element.getAsJsonObject();

            if (!place.has("properties") || !place.get("properties").isJsonObject()) {
                available.add(place);
                continue;
            }

            JsonObject properties = place.getAsJsonObject("properties");

            String hours = null;

            if (properties.has("opening_hours")
                    && properties.get("opening_hours").isJsonPrimitive()
                    && properties.get("opening_hours").getAsJsonPrimitive().isString()) {
                hours = properties.get("opening_hours").getAsString();
            }

            OpeningStatus status = evaluateOpeningHours(hours, visitTime);

            // keeps open places and places with unknown hours
            if (status != OpeningStatus.CLOSED) {
                available.add(place);
            }
        }

        return available;
    }

    // checks basic opening hours for a planned visit, complex schedules return UNKNOWN instead of guessing.
    public static OpeningStatus evaluateOpeningHours(String hours, LocalDateTime visitTime) {
            if (hours == null || visitTime == null || hours.isBlank())
                return OpeningStatus.UNKNOWN;

            if (hours.trim().equals("24/7"))
                return OpeningStatus.OPEN;

    // supports one weekday or a weekday range.
            Matcher match = Pattern.compile("(Mo|Tu|We|Th|Fr|Sa|Su)(?:-(Mo|Tu|We|Th|Fr|Sa|Su))?\\s+(\\d{2}:\\d{2})-(\\d{2}:\\d{2})").matcher(hours.trim());

            if (!match.matches())
                return OpeningStatus.UNKNOWN;

            String[] days = {"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"};

            int start = java.util.Arrays.asList(days).indexOf(match.group(1));
            int end = match.group(2) == null
                    ? start : java.util.Arrays.asList(days).indexOf(match.group(2));

            int today = visitTime.getDayOfWeek().getValue() - 1;

            boolean correctDay = start <= end
                    ? today >= start && today <= end
                    : today >= start || today <= end;

            try {
                LocalTime opening = LocalTime.parse(match.group(3));
                LocalTime closing = match.group(4).equals("24:00")
                        ? LocalTime.MAX : LocalTime.parse(match.group(4));

                // overnight schedules are not supported yet.
                if (!closing.isAfter(opening))
                    return OpeningStatus.UNKNOWN;

                boolean correctTime = !visitTime.toLocalTime().isBefore(opening) && visitTime.toLocalTime().isBefore(closing);

                return correctDay && correctTime
                        ? OpeningStatus.OPEN : OpeningStatus.CLOSED;

        } catch (RuntimeException exception) {
            return OpeningStatus.UNKNOWN;
        }
}

}