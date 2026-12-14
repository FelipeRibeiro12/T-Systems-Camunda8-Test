package com.feliperibeiro.saferoute.reading;

import io.swagger.v3.oas.annotations.media.Schema;

// Double instead of double so a missing value arrives as null and the evaluator can reject it
public record SensorReading(
        @Schema(description = "Identificador do sensor", example = "truck-09")
        String sensorId,
        @Schema(description = "Temperatura em °C. Faixa válida: -40 a 85. Ausente ou fora da faixa, "
                + "a leitura é rejeitada pelo processo", example = "15.0")
        Double temperature) {
}
