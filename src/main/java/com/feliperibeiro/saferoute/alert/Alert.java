package com.feliperibeiro.saferoute.alert;

import com.feliperibeiro.saferoute.reading.Severity;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

public record Alert(
        @Schema(description = "Derivado da instância do processo (ALERT-<key>)", example = "ALERT-2251799813685249")
        String alertId,
        @Schema(example = "2251799813685249")
        long processInstanceKey,
        @Schema(example = "truck-09")
        String sensorId,
        @Schema(description = "Temperatura em °C", example = "15.0")
        double temperature,
        @Schema(description = "WARNING fora de 2-8 °C; CRITICAL abaixo de 0 ou acima de 12 °C")
        Severity severity,
        @Schema(description = "Motivo calculado pelo worker evaluate-reading")
        String reason,
        Instant createdAt) {
}
