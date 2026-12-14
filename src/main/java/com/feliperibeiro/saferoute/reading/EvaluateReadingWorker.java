package com.feliperibeiro.saferoute.reading;

import io.camunda.client.annotation.JobWorker;
import io.camunda.client.annotation.Variable;
import io.camunda.client.exception.CamundaError;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class EvaluateReadingWorker {

    private static final Logger LOG = LoggerFactory.getLogger(EvaluateReadingWorker.class);
    static final String INVALID_READING_ERROR = "INVALID_READING";

    private final ReadingEvaluator readingEvaluator;

    public EvaluateReadingWorker(ReadingEvaluator readingEvaluator) {
        this.readingEvaluator = readingEvaluator;
    }

    // timeout: if this app dies in the middle of a job, Camunda hands the job to another worker after 30s
    @JobWorker(type = "evaluate-reading", timeout = 30_000)
    public ReadingEvaluation evaluateReading(@Variable String sensorId, @Variable Double temperature) {
        SensorReading reading = new SensorReading(sensorId, temperature);
        try {
            ReadingEvaluation evaluation = readingEvaluator.evaluate(reading);
            LOG.info("Sensor {} read {} °C -> {}", sensorId, temperature, evaluation.severity());
            return evaluation;
        } catch (InvalidReadingException exception) {
            LOG.warn("Rejected reading: {}", exception.getMessage());
            // bad data won't get better with a retry, so it goes to the error path drawn in the BPMN
            throw CamundaError.bpmnError(INVALID_READING_ERROR, exception.getMessage(),
                    Map.of("rejectionReason", exception.getMessage()));
        }
    }
}
