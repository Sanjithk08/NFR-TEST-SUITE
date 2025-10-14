#!/bin/bash

# Invalid USSD request script
echo "Sending invalid USSD request..."
curl -X POST http://localhost:8080/api/ussd \
  -H "Content-Type: application/json" \
  -d 'null' \
  -w "\nHTTP_CODE:%{http_code}\n" \
  -o /workspace/app/build/test-logs/last_response.txt

echo "Invalid request completed"