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
            summary = "Receives a temperature reading",
            description = "Starts one instance of the sensor-alert-process. The reading is not "
                    + "validated here: a reading without temperature, or outside -40 to 85 °C, is "
                    + "rejected by the process, not by the API. Alerts show up in GET /api/alerts.")
    @ApiResponse(
            responseCode = "202",
            description = "Reading accepted, the result comes later through the process",
            content = @Content(examples = @ExampleObject(value = "{\"processInstanceKey\": 2251799813685249}")))
    @ApiResponse(responseCode = "400", description = "Missing body or malformed JSON")
    @PostMapping
    public ResponseEntity<Map<String, Object>> receiveReading(@RequestBody SensorReading reading) {
        ProcessInstanceEvent processInstance = camundaClient.newCreateInstanceCommand()
                .bpmnProcessId(PROCESS_ID)
                .latestVersion()
                .variables(reading)
                .send()
                .join();

        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(Map.of("processInstanceKey", processInstance.getProcessInstanceKey()));
    }
}
