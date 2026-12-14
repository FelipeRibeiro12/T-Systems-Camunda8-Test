package com.feliperibeiro.saferoute.reading;

import io.swagger.v3.oas.annotations.media.Schema;

// Double instead of double so a missing value arrives as null and the evaluator can reject it
public record SensorReading(
        @Schema(description = "Sensor identifier", example = "truck-09")
        String sensorId,
        @Schema(description = "Temperature in °C. Valid range: -40 to 85. Missing or outside the range, "
                + "the reading is rejected by the process", example = "15.0")
        Double temperature) {
}
