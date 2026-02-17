package com.aspora.assignment.Service;

import com.aspora.assignment.Client.OpenWeatherClient;
import com.aspora.assignment.DTO.EventRequest;
import com.aspora.assignment.DTO.EventResponse;
import com.aspora.assignment.DTO.OpenWeatherResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventGuardServiceTest {

    @Mock
    private OpenWeatherClient weatherClient;

    @InjectMocks
    private EventGuardService service;

    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Helper to create a dummy forecast item with a dynamic date
    private OpenWeatherResponse.ForecastItem createForecast(LocalDateTime dateTime, int weatherId, double windSpeed, double rainProb) {
        return new OpenWeatherResponse.ForecastItem(
                123456L,
                new OpenWeatherResponse.Main(25.0, 50.0),
                List.of(new OpenWeatherResponse.Weather(weatherId, "Test", "Desc")),
                new OpenWeatherResponse.Wind(windSpeed),
                rainProb,
                dateTime.format(formatter)
        );
    }

    @Test
    void shouldReturnSafe_WhenWeatherIsClear() {
        // Use Tomorrow to stay within 5-day limit
        LocalDateTime startTime = LocalDateTime.now().plusDays(1).withHour(14).withMinute(0);
        LocalDateTime endTime = startTime.plusHours(3);

        OpenWeatherResponse mockResponse = new OpenWeatherResponse(List.of(
                createForecast(startTime, 800, 2.0, 0.0)
        ));

        when(weatherClient.fetchForecast(anyDouble(), anyDouble())).thenReturn(mockResponse);

        EventRequest request = new EventRequest("Picnic", new EventRequest.Location(10.0, 10.0), startTime, endTime);

        EventResponse response = service.analyzeEvent(request);

        assertEquals("Safe", response.classification());
        assertEquals(0, response.severity_score());
    }

    @Test
    void shouldReturnUnsafe_WhenThunderstormDetected() {
        LocalDateTime start = LocalDateTime.now().plusDays(1).withHour(14).withMinute(0);
        LocalDateTime end = start.plusHours(4);

        OpenWeatherResponse mockResponse = new OpenWeatherResponse(List.of(
                createForecast(start.plusHours(1), 200, 5.0, 0.8)
        ));

        when(weatherClient.fetchForecast(anyDouble(), anyDouble())).thenReturn(mockResponse);

        EventRequest request = new EventRequest("Concert", new EventRequest.Location(10.0, 10.0), start, end);

        EventResponse response = service.analyzeEvent(request);

        assertEquals("Unsafe", response.classification());
        assertTrue(response.reason().stream().anyMatch(r -> r.contains("Thunderstorm")));
    }

    @Test
    void shouldReturnUnsafe_WhenWindIsTooHigh() {
        LocalDateTime start = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0);
        LocalDateTime end = start.plusHours(4);

        OpenWeatherResponse mockResponse = new OpenWeatherResponse(List.of(
                createForecast(start.plusHours(1), 800, 20.0, 0.0) // 20 m/s = 72 km/h
        ));

        when(weatherClient.fetchForecast(anyDouble(), anyDouble())).thenReturn(mockResponse);

        EventRequest request = new EventRequest("Kite Flying", new EventRequest.Location(10.0, 10.0), start, end);

        EventResponse response = service.analyzeEvent(request);

        assertEquals("Unsafe", response.classification());
        assertTrue(response.reason().stream().anyMatch(r -> r.toLowerCase().contains("wind")));
    }

    @Test
    void shouldReturnRisky_WhenHighChanceOfRain() {
        LocalDateTime start = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0);
        LocalDateTime end = start.plusHours(4);

        OpenWeatherResponse mockResponse = new OpenWeatherResponse(List.of(
                createForecast(start.plusHours(1), 500, 5.0, 0.9)
        ));

        when(weatherClient.fetchForecast(anyDouble(), anyDouble())).thenReturn(mockResponse);

        EventRequest request = new EventRequest("Walk", new EventRequest.Location(10.0, 10.0), start, end);

        EventResponse response = service.analyzeEvent(request);

        assertEquals("Risky", response.classification());
        assertTrue(response.reason().stream().anyMatch(r -> r.toLowerCase().contains("rain")));
    }

    @Test
    void shouldReturnUnsafe_WithAlternateTimeRecommendation() {
        LocalDateTime start = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0);
        LocalDateTime end = start.plusHours(4);

        OpenWeatherResponse mockResponse = new OpenWeatherResponse(List.of(
                createForecast(start, 200, 5.0, 0.8)
        ));

        when(weatherClient.fetchForecast(anyDouble(), anyDouble())).thenReturn(mockResponse);

        EventRequest request = new EventRequest("Party", new EventRequest.Location(10.0, 10.0), start, end);

        EventResponse response = service.analyzeEvent(request);

        assertEquals("Unsafe", response.classification());
        assertNotNull(response.alternate_time_recommendation());

        String expectedDate = start.plusDays(1).toLocalDate().toString();
        assertTrue(response.alternate_time_recommendation().contains(expectedDate));
    }
}