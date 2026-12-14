package com.feliperibeiro.saferoute.alert;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

// in memory on purpose for the demo, it's lost on restart (a database would replace it)
@Component
public class AlertStore {

    private final Map<String, Alert> alertsById = new ConcurrentHashMap<>();

    /**
     * Returns the alert that ends up stored. If the same job runs twice (retry or timeout),
     * the second call gets the first alert back instead of creating a duplicate.
     */
    public Alert saveIfAbsent(Alert alert) {
        Alert existing = alertsById.putIfAbsent(alert.alertId(), alert);
        return existing != null ? existing : alert;
    }

    public List<Alert> findAll() {
        return alertsById.values().stream()
                .sorted(Comparator.comparing(Alert::createdAt).reversed())
                .toList();
    }
}
