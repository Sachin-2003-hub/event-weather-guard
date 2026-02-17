package com.aspora.assignment.Service;

import com.aspora.assignment.Client.OpenWeatherClient;
import com.aspora.assignment.DTO.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class EventGuardService {

    private final OpenWeatherClient weatherClient;
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public EventGuardService(OpenWeatherClient weatherClient) {
        this.weatherClient = weatherClient;
    }

    public EventResponse analyzeEvent(EventRequest request) {
        // 1. Validate Inputs (Edge Cases)
        validateRequest(request);

        // 2. Fetch Data
        OpenWeatherResponse rawData = weatherClient.fetchForecast(
                request.location().latitude(),
                request.location().longitude()
        );

        // 3. Filter Data
        List<EventResponse.HourlyForecast> windowForecasts = filterByTimeWindow(
                rawData, request.start_time(), request.end_time()
        );

        // 4. Handle "No Data" Edge Case (e.g., dates didn't align with forecast)
        if (windowForecasts.isEmpty()) {
            return new EventResponse(
                    "Unknown",
                    "No forecast data found for this time window. (Limit is 5 days)",
                    List.of("Event date might be too far in the future."),
                    new ArrayList<>(),
                    0,
                    null
            );
        }

        // 5. Apply Rules
        return applyClassificationRules(windowForecasts, request.start_time());
    }

    private void validateRequest(EventRequest request) {
        // Check Coordinates
        double lat = request.location().latitude();
        double lon = request.location().longitude();

        if (lat < -90 || lat > 90 || lon < -180 || lon > 180) {
            throw new IllegalArgumentException("Invalid coordinates. Latitude must be -90 to 90, Longitude -180 to 180.");
        }

        // Check Logic: End before Start
        if (request.end_time().isBefore(request.start_time())) {
            throw new IllegalArgumentException("End time cannot be before start time.");
        }

        // Check Logic: Past Event (Allow 1 hour buffer for 'just started' events)
        if (request.start_time().isBefore(LocalDateTime.now().minusHours(1))) {
            throw new IllegalArgumentException("Cannot forecast for past events.");
        }

        // Check Logic: Too far in future (> 5 days)
        if (request.start_time().isAfter(LocalDateTime.now().plusDays(5))) {
            throw new IllegalArgumentException("Event is too far in the future. OpenWeatherMap limit is 5 days.");
        }
    }

    private List<EventResponse.HourlyForecast> filterByTimeWindow(OpenWeatherResponse response, LocalDateTime start, LocalDateTime end) {
        List<EventResponse.HourlyForecast> result = new ArrayList<>();

        // Safety check: API might return null list on error
        if (response.list() == null) return result;

        for (OpenWeatherResponse.ForecastItem item : response.list()) {
            LocalDateTime chunkStart = LocalDateTime.parse(item.dtTxt(), formatter);
            LocalDateTime chunkEnd = chunkStart.plusHours(3);

            if (chunkStart.isBefore(end) && chunkEnd.isAfter(start)) {
                int rainProbPercent = (int) (item.pop() * 100);
                double windKmh = item.wind().speed() * 3.6;

                // Safety check: weather list might be empty
                int weatherCode = 800; // Default to Clear
                if (item.weather() != null && !item.weather().isEmpty()) {
                    weatherCode = item.weather().get(0).id();
                }

                result.add(new EventResponse.HourlyForecast(
                        item.dtTxt(),
                        rainProbPercent,
                        Math.round(windKmh * 100.0) / 100.0,
                        weatherCode
                ));
            }
        }
        return result;
    }

    private EventResponse applyClassificationRules(List<EventResponse.HourlyForecast> forecasts, LocalDateTime eventStart) {
        String status = "Safe";
        List<String> reasons = new ArrayList<>();
        int severityScore = 0;

        for (EventResponse.HourlyForecast forecast : forecasts) {
            int code = forecast.weather_code();

            // Rule 1: Thunderstorm
            if (code >= 200 && code < 300) {
                status = "Unsafe";
                reasons.add("Thunderstorm detected at " + forecast.time());
                severityScore = 100;
            }
            // Rule 2: High Wind
            else if (forecast.wind_kmh() > 40.0) {
                if (!status.equals("Unsafe")) {
                    status = "Unsafe";
                    reasons.add("High wind speed of " + forecast.wind_kmh() + " km/h");
                    severityScore = Math.max(severityScore, 90);
                }
            }
            // Rule 3: High Rain Probability
            else if (forecast.rain_prob() > 60) {
                if (!status.equals("Unsafe")) {
                    status = "Risky";
                    reasons.add("High chance of rain (" + forecast.rain_prob() + "%)");
                    severityScore = Math.max(severityScore, 60);
                }
            }
        }
        if (reasons.isEmpty()) {
            reasons.add("No significant weather hazards detected.");
        }

        String summary = status.equals("Safe") ? "Conditions look good." : "Weather conditions may impact event.";
        String recommendation = status.equals("Unsafe") ? "Reschedule to " + eventStart.plusDays(1).toLocalDate() : null;

        return new EventResponse(status, summary, reasons, forecasts, severityScore, recommendation);
    }
}