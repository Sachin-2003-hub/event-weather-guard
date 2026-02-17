package com.aspora.assignment.Client;

import com.aspora.assignment.DTO.OpenWeatherResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class OpenWeatherClient {

    private final RestClient restClient;
    private final String apiKey;
    private final String baseUrl;

    public OpenWeatherClient(@Value("${weather.api.key}") String apiKey,
                             @Value("${weather.api.url}") String baseUrl) {
        // Manually create the builder here
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
    }

    public OpenWeatherResponse fetchForecast(double lat, double lon) {
        String uri = UriComponentsBuilder.fromUriString(baseUrl)
                .path("/forecast")
                .queryParam("lat", lat)
                .queryParam("lon", lon)
                .queryParam("appid", apiKey)
                .queryParam("units", "metric")
                .build()
                .toUriString();

        return restClient.get()
                .uri(uri)
                .retrieve()
                .onStatus(status -> status.value() == 429, (request, response) -> {
                    throw new ResponseStatusException(
                            HttpStatus.SERVICE_UNAVAILABLE,
                            "Weather service is currently busy. Please try again later."
                    );
                })
                // Catch other 4xx errors (like 401 or 404)
                .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "External API error: " + response.getStatusCode()
                    );
                })
                .body(OpenWeatherResponse.class);
    }
}
