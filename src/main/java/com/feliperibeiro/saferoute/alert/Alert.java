package com.feliperibeiro.saferoute.alert;

import com.feliperibeiro.saferoute.reading.Severity;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

public record Alert(
        @Schema(description = "Derived from the process instance key (ALERT-<key>)", example = "ALERT-2251799813685249")
        String alertId,
        @Schema(example = "2251799813685249")
        long processInstanceKey,
        @Schema(example = "truck-09")
        String sensorId,
        @Schema(description = "Temperature in °C", example = "15.0")
        double temperature,
        @Schema(description = "WARNING outside 2-8 °C; CRITICAL below 0 or above 12 °C")
        Severity severity,
        @Schema(description = "Reason calculated by the evaluate-reading worker")
        String reason,
        Instant createdAt) {
}
