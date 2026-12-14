package com.feliperibeiro.saferoute.reading;

// the field names become process variables, the gateway reads "severity"
public record ReadingEvaluation(Severity severity, String reason) {
}
