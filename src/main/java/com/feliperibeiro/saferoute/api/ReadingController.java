package com.feliperibeiro.saferoute.api;

import com.feliperibeiro.saferoute.reading.SensorReading;
import io.camunda.client.CamundaClient;
import io.camunda.client.api.response.ProcessInstanceEvent;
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
