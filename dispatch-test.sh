#!/bin/bash
# End-to-end dispatch check: hook -> order -> ACCEPTED -> READY -> offer -> accept.
# Usage: ./dispatch-test.sh                      (local)
#        ./dispatch-test.sh https://your-live-url (deployed)
B=${1:-http://localhost:8080}
j() { python3 -c 'import sys,json; d=json.load(sys.stdin); print(eval(sys.argv[1]))' "$1"; }
H='Content-Type: application/json'

echo "1) eval hook"
A=$(curl -s -X POST "$B/api/eval/actors" -H "$H" \
  -d '{"riders":1,"restaurants":1,"customers":1,"near":{"lat":19.07,"lng":72.87},"rider_capacity":2}')
RID=$(echo "$A" | j "d['riders'][0]['id']");       RT=$(echo "$A" | j "d['riders'][0]['token']")
SID=$(echo "$A" | j "d['restaurants'][0]['id']");  ST=$(echo "$A" | j "d['restaurants'][0]['token']")
CT=$(echo "$A" | j "d['customers'][0]['token']")
echo "   rider $RID, restaurant $SID"

echo "2) customer places order"
O=$(curl -s -X POST "$B/api/orders" -H "$H" -H "Authorization: Bearer $CT" \
  -H "Idempotency-Key: smoke-$(date +%s)" -d "{\"restaurantId\":\"$SID\",\"total\":250}")
OID=$(echo "$O" | j "d['id']")
echo "   order $OID"

echo "2b) payment webhook (signed), then a replay of the same event"
SECRET=${PAYMENT_WEBHOOK_SECRET:-dev-webhook-secret}
BODY="{\"id\":\"evt-$(date +%s)\",\"type\":\"payment.succeeded\",\"data\":{\"order_id\":\"$OID\",\"amount\":250}}"
T=$(date +%s)
SIG=$(printf '%s' "$T.$BODY" | openssl dgst -sha256 -hmac "$SECRET" | sed 's/^.*= //')
for N in first replay; do
  curl -s -w "   $N -> %{http_code}\n" -X POST "$B/api/payments/webhook" -H "$H" -H "X-Signature: t=$T,v1=$SIG" -d "$BODY"
done
curl -s -o /dev/null -w "   forged -> %{http_code} (should be 401)\n" -X POST "$B/api/payments/webhook" -H "$H" -H "X-Signature: t=$T,v1=deadbeef" -d "$BODY"

echo "3) restaurant: ACCEPTED, READY"
for S in ACCEPTED READY; do
  curl -s -o /dev/null -w "   $S -> %{http_code}\n" -X POST "$B/api/orders/$OID/status" \
    -H "$H" -H "Authorization: Bearer $ST" -d "{\"status\":\"$S\"}"
done

echo "4) wait for the worker, then rider checks offers"
sleep 3
OF=$(curl -s "$B/api/riders/$RID/offers" -H "Authorization: Bearer $RT")
echo "   $OF"
OFID=$(echo "$OF" | j "d['offers'][0]['offer_id']")

echo "5) rider accepts"
curl -s -o /dev/null -w "   accept -> %{http_code}\n" -X POST \
  "$B/api/riders/$RID/offers/$OFID/accept" -H "Authorization: Bearer $RT"

echo "6) live tracking: open the stream, rider sends a ping"
curl -sN "$B/api/orders/$OID/track" -H "Authorization: Bearer $CT" > /tmp/tl-track.txt &
CURL_PID=$!
sleep 2
curl -s -o /dev/null -X POST "$B/api/riders/$RID/location" -H "$H" -H "Authorization: Bearer $RT" -d '{"lat":19.075,"lng":72.875}'
sleep 2
kill $CURL_PID 2>/dev/null
sed 's/^/   /' /tmp/tl-track.txt

echo "7) order now"
curl -s "$B/api/orders/$OID" -H "Authorization: Bearer $CT"; echo
