package com.feliperibeiro.saferoute.api;

import com.feliperibeiro.saferoute.reading.SensorReading;
import io.camunda.client.CamundaClient;
import io.camunda.client.api.response.ProcessInstanceEvent;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Entry point that plays the role of the sensor gateway: each reading starts one process instance.
 * No validation here on purpose, the process decides what a bad reading is.
 */
@RestController
@RequestMapping("/api/readings")
public class ReadingController {

    static final String PROCESS_ID = "sensor-alert-process";

    private final CamundaClient camundaClient;

    public ReadingController(CamundaClient camundaClient) {
        this.camundaClient = camundaClient;
    }

    @Tag(name = "Readings")
    @Operation(
            summary = "Recebe uma leitura de temperatura",
            description = "Inicia uma instância do processo sensor-alert-process. A leitura não é "
                    + "validada aqui: leitura sem temperatura ou fora de -40 a 85 °C é rejeitada "
                    + "pelo processo, não pela API. Alertas gerados aparecem em GET /api/alerts.")
    @ApiResponse(
            responseCode = "202",
            description = "Leitura aceita, o resultado vem depois pelo processo",
            content = @Content(examples = @ExampleObject(value = "{\"processInstanceKey\": 2251799813685249}")))
    @ApiResponse(responseCode = "400", description = "Corpo ausente ou JSON malformado")
    @PostMapping
    public ResponseEntity<Map<String, Object>> receiveReading(@RequestBody SensorReading reading) {
        ProcessInstanceEvent processInstance = camundaClient.newCreateInstanceCommand()
                .bpmnProcessId(PROCESS_ID)
                .latestVersion()
                .variables(reading)
                .send()
                .join();

        // 202: the reading was accepted, the result comes later through the process
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(Map.of("processInstanceKey", processInstance.getProcessInstanceKey()));
    }
}
