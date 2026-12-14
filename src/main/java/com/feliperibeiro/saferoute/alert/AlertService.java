package com.feliperibeiro.saferoute.alert;

import java.time.Clock;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AlertService {

    private final AlertStore alertStore;
    private final NotificationChannel notificationChannel;
    private final Clock clock;

    // with two constructors Spring needs to be told which one to use, otherwise it looks for a default one and fails
    @Autowired
    public AlertService(AlertStore alertStore, NotificationChannel notificationChannel) {
        this(alertStore, notificationChannel, Clock.systemUTC());
    }

    // used by the tests to get a fixed time
    AlertService(AlertStore alertStore, NotificationChannel notificationChannel, Clock clock) {
        this.alertStore = alertStore;
        this.notificationChannel = notificationChannel;
        this.clock = clock;
    }

    /**
     * Saves first and notifies after. If the notification fails, the retry finds the alert
     * already saved, so the alert exists once even if the job runs more than once.
     */
    public Alert createAlert(AlertRequest request) {
        Alert newAlert = new Alert(
                alertIdFor(request.processInstanceKey()),
                request.processInstanceKey(),
                request.sensorId(),
                request.temperature(),
                request.severity(),
                request.reason(),
                Instant.now(clock));

        Alert storedAlert = alertStore.saveIfAbsent(newAlert);
        notificationChannel.send(storedAlert);
        return storedAlert;
    }

    // one reading = one process instance, so its key is a natural id for the alert
    static String alertIdFor(long processInstanceKey) {
        return "ALERT-" + processInstanceKey;
    }
}
