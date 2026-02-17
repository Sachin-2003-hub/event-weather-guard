package com.aspora.assignment.DTO;

import java.time.LocalDateTime;

public record EventRequest(
        String name,
        Location location,
        LocalDateTime start_time,
        LocalDateTime end_time
) {
    public record Location(double latitude, double longitude) {
    }
}
