#!/bin/bash

# Huge payload request script
echo "Sending huge payload request..."

# Create a large payload (1MB+)
large_data=$(printf 'A%.0s' {1..1048576})

curl -X POST http://localhost:8080/api/ussd \
  -H "Content-Type: application/json" \
  -d "{\"msisdn\":\"1234567890\",\"message\":\"$large_data\",\"sessionId\":\"test123\"}" \
  -w "\nHTTP_CODE:%{http_code}\n" \
  -o /workspace/app/build/test-logs/last_response.txt

echo "Huge payload request completed"