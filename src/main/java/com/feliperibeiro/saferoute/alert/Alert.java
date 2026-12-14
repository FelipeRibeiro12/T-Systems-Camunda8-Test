package com.feliperibeiro.saferoute.alert;

import com.feliperibeiro.saferoute.reading.Severity;
import java.time.Instant;

public record Alert(
        String alertId,
        long processInstanceKey,
        String sensorId,
        double temperature,
        Severity severity,
        String reason,
        Instant createdAt) {
}
