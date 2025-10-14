#!/bin/bash
# Invalid USSD request script

echo "Sending invalid USSD request..."

# Simulate an invalid USSD request (null/malformed data)
curl -X POST http://localhost:8080/ussd \
  -H "Content-Type: application/json" \
  -d 'null' \
  --connect-timeout 5 \
  --max-time 10 \
  --silent \
  --show-error \
  --fail \
  || echo "Invalid request completed (expected to fail)"

echo "Invalid request completed"