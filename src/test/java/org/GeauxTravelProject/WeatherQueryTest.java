package org.GeauxTravelProject;
import org.GeauxTravelProject.service.WeatherQuery;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;



public class WeatherQueryTest {
    @Test
    void testInvalidLatitude() {
        String result = WeatherQuery.getSixteenDayForecast(100.0, -91.1871);

        assertEquals("Invalid coordinates.", result);
    }

    @Test
    void testInvalidLongitude() {
        String result = WeatherQuery.getSixteenDayForecast(30.4515, 200.0);

       assertEquals("Invalid coordinates.", result);
    }

    @Test
    void testSixteenDayForecast() {
        double latitude = 30.4515;
        double longitude = -91.1871;

        String forecast = WeatherQuery.getSixteenDayForecast(latitude, longitude);

        long dayCount = forecast.lines()
        .filter(line -> line.startsWith("Date: "))
        .count();

        assertEquals(16, dayCount, "Forecast should contain exactly 16 days.");

        assertTrue(forecast.contains("High:"));
        assertTrue(forecast.contains("Low:"));
        assertTrue(forecast.contains("Precipitation:"));
        assertTrue(forecast.contains("Condition:"));
    }

    @Test
    void testInvalidLatitudeBelowMinimum() {
        String result = WeatherQuery.getSixteenDayForecast(-100.0, -91.1871);

        assertEquals("Invalid coordinates.", result);
    }

    @Test
    void testInvalidLongitudeBelowMinimum () {
    String result = WeatherQuery.getSixteenDayForecast(30.4515, -200.0);

    assertEquals("Invalid coordinates.", result);
    }
}
