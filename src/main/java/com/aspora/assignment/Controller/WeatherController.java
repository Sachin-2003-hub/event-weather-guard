package com.aspora.assignment.Controller;

import com.aspora.assignment.DTO.EventRequest;
import com.aspora.assignment.DTO.EventResponse;
import com.aspora.assignment.Service.EventGuardService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/event-forecast")
public class WeatherController {
    private final EventGuardService service;

    public WeatherController(EventGuardService service) {
        this.service = service;
    }

    @PostMapping
    public EventResponse checkEvent(@RequestBody EventRequest request) {
        return service.analyzeEvent(request);
    }
}
