#!/bin/bash
# Huge payload USSD request script

echo "Sending huge payload USSD request..."

# Generate a large payload (10MB of data)
LARGE_DATA=$(python3 -c "print('A' * 10485760)")

# Simulate a huge USSD request
curl -X POST http://localhost:8080/ussd \
  -H "Content-Type: application/json" \
  -d "{
    \"sessionId\": \"12345\",
    \"phoneNumber\": \"1234567890\",
    \"text\": \"*123#\",
    \"serviceCode\": \"*123#\",
    \"largeData\": \"$LARGE_DATA\"
  }" \
  --connect-timeout 5 \
  --max-time 10 \
  --silent \
  --show-error \
  --fail \
  || echo "Huge request completed (expected to fail due to size)"

echo "Huge request completed"