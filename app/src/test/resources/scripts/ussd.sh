#!/bin/bash
# Valid USSD request script

echo "Sending valid USSD request..."

# Simulate a valid USSD request
curl -X POST http://localhost:8080/ussd \
  -H "Content-Type: application/json" \
  -d '{
    "sessionId": "12345",
    "phoneNumber": "1234567890",
    "text": "*123#",
    "serviceCode": "*123#"
  }' \
  --connect-timeout 5 \
  --max-time 10 \
  --silent \
  --show-error \
  --fail \
  || echo "Request completed (service may not be running)"

echo "Valid request completed"