package com.feliperibeiro.saferoute.alert;

import com.feliperibeiro.saferoute.reading.Severity;
import io.camunda.client.annotation.JobWorker;
import io.camunda.client.annotation.Variable;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.exception.CamundaError;
import java.time.Duration;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class CreateAlertWorker {

    private static final Logger LOG = LoggerFactory.getLogger(CreateAlertWorker.class);
    static final Duration RETRY_BACKOFF = Duration.ofSeconds(10);

    private final AlertService alertService;

    public CreateAlertWorker(AlertService alertService) {
        this.alertService = alertService;
    }

    @JobWorker(type = "create-alert", timeout = 30_000)
    public Map<String, Object> createAlert(
            ActivatedJob job,
            @Variable String sensorId,
            @Variable Double temperature,
            @Variable Severity severity,
            @Variable String reason) {
        AlertRequest request = new AlertRequest(
                job.getProcessInstanceKey(), sensorId, temperature, severity, reason);
        try {
            Alert alert = alertService.createAlert(request);
            return Map.of("alertId", alert.alertId());
        } catch (NotificationUnavailableException exception) {
            int retriesLeft = job.getRetries() - 1;
            LOG.warn("Could not notify alert for sensor {}, retries left: {}", sensorId, retriesLeft);
            // the channel is probably down for a short time, so wait before trying again instead of
            // hammering it. When retries reach 0 Camunda opens an incident that shows up in Operate
            throw CamundaError.jobError(exception.getMessage(), null, retriesLeft, RETRY_BACKOFF);
        }
    }
}
