package com.feliperibeiro.saferoute.reading;

import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Rules for refrigerated cargo (vaccines, food): it has to stay between 2 and 8 °C.
 * Kept apart from the worker so the rules can be tested without Camunda running.
 */
@Component
public class ReadingEvaluator {

    static final double SAFE_MIN = 2.0;
    static final double SAFE_MAX = 8.0;
    // a short trip outside the safe range is usually recoverable, past these limits the cargo is at risk
    static final double TOLERANCE_MIN = 0.0;
    static final double TOLERANCE_MAX = 12.0;
    // outside this the sensor itself is broken, it can't measure it
    static final double SENSOR_MIN = -40.0;
    static final double SENSOR_MAX = 85.0;

    public ReadingEvaluation evaluate(SensorReading reading) {
        validate(reading);
        double temperature = reading.temperature();

        if (temperature >= SAFE_MIN && temperature <= SAFE_MAX) {
            return new ReadingEvaluation(Severity.NORMAL, "Temperature inside the safe range");
        }
        if (temperature >= TOLERANCE_MIN && temperature <= TOLERANCE_MAX) {
            return new ReadingEvaluation(Severity.WARNING,
                    format("Temperature %.1f °C is outside 2-8 °C but still recoverable", temperature));
        }
        return new ReadingEvaluation(Severity.CRITICAL,
                format("Temperature %.1f °C puts the cargo at risk", temperature));
    }

    private void validate(SensorReading reading) {
        if (reading == null || reading.sensorId() == null || reading.sensorId().isBlank()) {
            throw new InvalidReadingException("Reading without sensorId");
        }
        if (reading.temperature() == null) {
            throw new InvalidReadingException("Reading from " + reading.sensorId() + " without temperature");
        }
        double temperature = reading.temperature();
        if (temperature < SENSOR_MIN || temperature > SENSOR_MAX) {
            throw new InvalidReadingException(format(
                    "Temperature %.1f °C from %s is outside what the sensor can measure",
                    temperature, reading.sensorId()));
        }
    }

    // fixed locale so the message is the same on any machine (pt-BR would print 8,5)
    private static String format(String template, Object... values) {
        return String.format(Locale.ROOT, template, values);
    }
}
