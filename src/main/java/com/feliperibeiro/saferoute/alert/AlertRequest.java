package com.feliperibeiro.saferoute.alert;

import com.feliperibeiro.saferoute.reading.Severity;

public record AlertRequest(
        long processInstanceKey,
        String sensorId,
        double temperature,
        Severity severity,
        String reason) {
}
