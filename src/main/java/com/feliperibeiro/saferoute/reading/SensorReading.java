package com.feliperibeiro.saferoute.reading;

// Double instead of double so a missing value arrives as null and the evaluator can reject it
public record SensorReading(String sensorId, Double temperature) {
}
