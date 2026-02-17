package com.aspora.assignment.DTO;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record OpenWeatherResponse(List<ForecastItem> list) {
    public record ForecastItem(
            long dt,
            Main main,
            List<Weather> weather,
            Wind wind,
            double pop, // Probability of precipitation (0 to 1)
            @JsonProperty("dt_txt") String dtTxt
    ) {
    }

    public record Main(double temp, double humidity) {
    }

    public record Weather(int id, String main, String description) {
    }

    public record Wind(double speed) {
    } // Speed in meters/sec
}
