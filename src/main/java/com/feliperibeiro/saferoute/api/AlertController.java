package com.feliperibeiro.saferoute.api;

import com.feliperibeiro.saferoute.alert.Alert;
import com.feliperibeiro.saferoute.alert.AlertStore;
import com.feliperibeiro.saferoute.alert.NotificationChannel;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AlertController {

    private final AlertStore alertStore;
    private final NotificationChannel notificationChannel;

    public AlertController(AlertStore alertStore, NotificationChannel notificationChannel) {
        this.alertStore = alertStore;
        this.notificationChannel = notificationChannel;
    }

    @GetMapping("/alerts")
    public List<Alert> listAlerts() {
        return alertStore.findAll();
    }

    // demo only: simulates the notification provider going down
    @PostMapping("/notification-channel/outage")
    public Map<String, Boolean> startOutage() {
        notificationChannel.setAvailable(false);
        return Map.of("available", notificationChannel.isAvailable());
    }

    @DeleteMapping("/notification-channel/outage")
    public Map<String, Boolean> endOutage() {
        notificationChannel.setAvailable(true);
        return Map.of("available", notificationChannel.isAvailable());
    }
}
