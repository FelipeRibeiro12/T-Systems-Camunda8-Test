package com.feliperibeiro.saferoute.alert;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.feliperibeiro.saferoute.reading.Severity;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AlertServiceTest {

    private final Clock fixedClock = Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC);

    private AlertStore alertStore;
    private NotificationChannel notificationChannel;
    private AlertService alertService;

    @BeforeEach
    void setUp() {
        alertStore = new AlertStore();
        notificationChannel = new NotificationChannel();
        alertService = new AlertService(alertStore, notificationChannel, fixedClock);
    }

    @Test
    void createsAlertWithIdFromProcessInstance() {
        Alert alert = alertService.createAlert(criticalReading(42L));

        assertThat(alert.alertId()).isEqualTo("ALERT-42");
        assertThat(alertStore.findAll()).containsExactly(alert);
    }

    // same job running twice (retry or timeout) must not create two alerts
    @Test
    void runningTwiceKeepsOneAlert() {
        Alert first = alertService.createAlert(criticalReading(42L));
        Alert second = alertService.createAlert(criticalReading(42L));

        assertThat(second).isEqualTo(first);
        assertThat(alertStore.findAll()).hasSize(1);
    }

    @Test
    void failsWhenChannelIsDownButKeepsAlertForTheRetry() {
        notificationChannel.setAvailable(false);

        assertThatThrownBy(() -> alertService.createAlert(criticalReading(42L)))
                .isInstanceOf(NotificationUnavailableException.class);
        assertThat(alertStore.findAll()).hasSize(1);

        notificationChannel.setAvailable(true);
        Alert retried = alertService.createAlert(criticalReading(42L));

        assertThat(retried.alertId()).isEqualTo("ALERT-42");
        assertThat(alertStore.findAll()).hasSize(1);
    }

    private AlertRequest criticalReading(long processInstanceKey) {
        return new AlertRequest(processInstanceKey, "truck-01", 15.0, Severity.CRITICAL, "Too hot");
    }
}
