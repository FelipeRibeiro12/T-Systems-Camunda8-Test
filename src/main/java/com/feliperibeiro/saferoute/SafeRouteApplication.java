package com.feliperibeiro.saferoute;

import io.camunda.client.annotation.Deployment;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// deploying the model on startup keeps the BPMN and the workers on the same version
@SpringBootApplication
@Deployment(resources = "classpath*:/bpmn/*.bpmn")
public class SafeRouteApplication {

    public static void main(String[] args) {
        SpringApplication.run(SafeRouteApplication.class, args);
    }
}
