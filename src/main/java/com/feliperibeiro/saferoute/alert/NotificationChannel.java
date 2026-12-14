package com.feliperibeiro.saferoute.alert;

import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Stands in for the real channel (SMS, e-mail, Teams). It can be switched off through the API
 * to show what happens when an external system is down: job fails, Camunda retries, then raises an incident.
 */
@Component
public class NotificationChannel {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationChannel.class);

    // AtomicBoolean because the REST thread changes it while worker threads read it
    private final AtomicBoolean available = new AtomicBoolean(true);

    public void send(Alert alert) {
        if (!available.get()) {
            throw new NotificationUnavailableException("Notification channel is down");
        }
        LOG.warn(">>> ALERT {} | sensor {} | {} | {}",
                alert.alertId(), alert.sensorId(), alert.severity(), alert.reason());
    }

    public void setAvailable(boolean isAvailable) {
        available.set(isAvailable);
        LOG.info("Notification channel is now {}", isAvailable ? "UP" : "DOWN");
    }

    public boolean isAvailable() {
        return available.get();
    }
}
