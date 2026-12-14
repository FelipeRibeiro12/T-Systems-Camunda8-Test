#!/usr/bin/env bash
# Sends one reading of each kind so every path of the process shows up in Operate.
set -euo pipefail

API="${API:-http://localhost:8090/api/readings}"

send() {
  echo "-> $1"
  curl -s -X POST "$API" -H "Content-Type: application/json" -d "$2"
  echo
}

send "normal (5 °C)"            '{"sensorId": "truck-01", "temperature": 5.0}'
send "warning (10 °C)"          '{"sensorId": "truck-02", "temperature": 10.0}'
send "critical (15 °C)"         '{"sensorId": "truck-03", "temperature": 15.0}'
send "invalid (no temperature)" '{"sensorId": "truck-04"}'
send "invalid (sensor broken)"  '{"sensorId": "truck-05", "temperature": 150.0}'
