package com.feliperibeiro.saferoute.api;

import com.feliperibeiro.saferoute.alert.Alert;
import com.feliperibeiro.saferoute.alert.AlertStore;
import com.feliperibeiro.saferoute.alert.NotificationChannel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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

    @Tag(name = "Alerts")
    @Operation(
            summary = "Lists the alerts created",
            description = "Alerts saved by the create-alert worker. The store is in memory, "
                    + "so the list is empty again after a restart.")
    @ApiResponse(responseCode = "200", description = "List of alerts, empty if none was created")
    @GetMapping("/alerts")
    public List<Alert> listAlerts() {
        return alertStore.findAll();
    }

    @Tag(name = "Demo")
    @Operation(
            summary = "Simulates the notification provider going down",
            description = "Demo only. While the channel is down, the create-alert worker fails, "
                    + "retries 3 times, 10 s apart, and Camunda opens an incident.")
    @ApiResponse(
            responseCode = "200",
            description = "Channel marked as unavailable",
            content = @Content(examples = @ExampleObject(value = "{\"available\": false}")))
    @PostMapping("/notification-channel/outage")
    public Map<String, Boolean> startOutage() {
        notificationChannel.setAvailable(false);
        return Map.of("available", notificationChannel.isAvailable());
    }

    @Tag(name = "Demo")
    @Operation(
            summary = "Ends the simulated provider outage",
            description = "Demo only. After this, the incident open in Operate can be retried "
                    + "and the alert is created.")
    @ApiResponse(
            responseCode = "200",
            description = "Channel marked as available",
            content = @Content(examples = @ExampleObject(value = "{\"available\": true}")))
    @DeleteMapping("/notification-channel/outage")
    public Map<String, Boolean> endOutage() {
        notificationChannel.setAvailable(true);
        return Map.of("available", notificationChannel.isAvailable());
    }
}
