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
            summary = "Lista os alertas criados",
            description = "Alertas salvos pelo worker create-alert. O store é em memória, "
                    + "então a lista zera quando a aplicação reinicia.")
    @ApiResponse(responseCode = "200", description = "Lista de alertas, vazia se nenhum foi criado")
    @GetMapping("/alerts")
    public List<Alert> listAlerts() {
        return alertStore.findAll();
    }

    @Tag(name = "Demo")
    @Operation(
            summary = "Simula a queda do provedor de notificação",
            description = "Só para demonstração. Com o canal fora, o worker create-alert falha, "
                    + "tenta 3 vezes com 10 s de intervalo e o Camunda abre um incidente.")
    @ApiResponse(
            responseCode = "200",
            description = "Canal marcado como indisponível",
            content = @Content(examples = @ExampleObject(value = "{\"available\": false}")))
    @PostMapping("/notification-channel/outage")
    public Map<String, Boolean> startOutage() {
        notificationChannel.setAvailable(false);
        return Map.of("available", notificationChannel.isAvailable());
    }

    @Tag(name = "Demo")
    @Operation(
            summary = "Encerra a queda simulada do provedor",
            description = "Só para demonstração. Depois disso, o incidente aberto no Operate "
                    + "pode ser retentado e o alerta é criado.")
    @ApiResponse(
            responseCode = "200",
            description = "Canal marcado como disponível",
            content = @Content(examples = @ExampleObject(value = "{\"available\": true}")))
    @DeleteMapping("/notification-channel/outage")
    public Map<String, Boolean> endOutage() {
        notificationChannel.setAvailable(true);
        return Map.of("available", notificationChannel.isAvailable());
    }
}
