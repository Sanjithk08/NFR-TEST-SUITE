#!/bin/bash

# Valid USSD request script
echo "Sending valid USSD request..."
curl -X POST http://localhost:8080/api/ussd \
  -H "Content-Type: application/json" \
  -d '{"msisdn":"1234567890","message":"*123#","sessionId":"test123"}' \
  -w "\nHTTP_CODE:%{http_code}\n" \
  -o /workspace/app/build/test-logs/last_response.txt

echo "Valid request completed"