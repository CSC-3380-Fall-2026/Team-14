package org.GeauxTravelProject;

import org.GeauxTravelProject.service.DailyForecast;
import org.GeauxTravelProject.service.FlightAPI;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class FlightTest {

    @Test
    void flightvalues() {
        FlightAPI day = new generateFlight(
                "2026-10-31", 80.5, 62.3, 0.25, "Cloudy"
        );

        assertEquals("2026-10-31", day.getDate());
        assertEquals(80.5, day.getHighTemperature());
        assertEquals(62.3, day.getLowTemperature());
        assertEquals(0.25, day.getPrecipitation());
        assertEquals("Cloudy", day.getCondition());


    }
}
