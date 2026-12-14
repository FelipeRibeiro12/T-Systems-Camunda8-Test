package com.feliperibeiro.saferoute.reading;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReadingEvaluatorTest {

    private final ReadingEvaluator readingEvaluator = new ReadingEvaluator();

    // limits included on purpose, 2.0 and 8.0 are still safe
    @ParameterizedTest
    @CsvSource({
            "2.0, NORMAL",
            "5.0, NORMAL",
            "8.0, NORMAL",
            "0.0, WARNING",
            "1.9, WARNING",
            "8.1, WARNING",
            "12.0, WARNING",
            "-0.1, CRITICAL",
            "12.1, CRITICAL",
            "30.0, CRITICAL"
    })
    void classifiesTemperature(double temperature, Severity expectedSeverity) {
        ReadingEvaluation evaluation = readingEvaluator.evaluate(new SensorReading("truck-01", temperature));

        assertThat(evaluation.severity()).isEqualTo(expectedSeverity);
    }

    @Test
    void rejectsReadingWithoutSensorId() {
        assertThatThrownBy(() -> readingEvaluator.evaluate(new SensorReading(" ", 5.0)))
                .isInstanceOf(InvalidReadingException.class);
    }

    @Test
    void rejectsReadingWithoutTemperature() {
        assertThatThrownBy(() -> readingEvaluator.evaluate(new SensorReading("truck-01", null)))
                .isInstanceOf(InvalidReadingException.class);
    }

    @Test
    void rejectsTemperatureTheSensorCannotMeasure() {
        assertThatThrownBy(() -> readingEvaluator.evaluate(new SensorReading("truck-01", 150.0)))
                .isInstanceOf(InvalidReadingException.class)
                .hasMessageContaining("outside what the sensor can measure");
    }
}
