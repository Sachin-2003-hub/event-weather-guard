package com.aspora.assignment.DTO;

import java.util.List;

public record EventResponse(
        String classification,
        String summary,
        List<String> reason,
        List<HourlyForecast> event_window_forecast,
        Integer severity_score,
        String alternate_time_recommendation
) {
    public record HourlyForecast(
            String time,
            int rain_prob,
            double wind_kmh,
            int weather_code
    ) {
    }
}
