#!/usr/bin/env bash
# 결제, 차량 서비스가 아직 없을 때 그 서비스의 이벤트를 흉내 내서 Kafka에 넣는다.
# 사용: scripts/publish-event.sh <PaymentCompleted|PaymentFailed|VehicleAssigned|VehicleAssignmentFailed|PaymentRefunded> <subscriptionId> [값]
set -euo pipefail
type=$1; sid=$2; value=${3:-}
case "$type" in
  PaymentCompleted)        topic=payment.events; payload="{\"subscriptionId\":\"$sid\",\"paymentId\":\"${value:-pay-$RANDOM}\",\"amount\":0}" ;;
  PaymentFailed)           topic=payment.events; payload="{\"subscriptionId\":\"$sid\",\"reason\":\"${value:-한도 초과}\"}" ;;
  PaymentRefunded)         topic=payment.events; payload="{\"subscriptionId\":\"$sid\",\"paymentId\":\"${value:-pay-1}\"}" ;;
  VehicleAssigned)         topic=vehicle.events; payload="{\"subscriptionId\":\"$sid\",\"vehicleId\":\"${value:-12가3456}\"}" ;;
  VehicleAssignmentFailed) topic=vehicle.events; payload="{\"subscriptionId\":\"$sid\",\"reason\":\"${value:-재고 없음}\"}" ;;
  *) echo "unknown type: $type" >&2; exit 1 ;;
esac
event="{\"eventId\":\"$(cat /proc/sys/kernel/random/uuid 2>/dev/null || uuidgen)\",\"type\":\"$type\",\"aggregateId\":\"$sid\",\"occurredAt\":\"$(date -u +%Y-%m-%dT%H:%M:%SZ)\",\"payload\":$payload}"
echo "$sid|$event" | docker compose exec -T kafka /opt/kafka/bin/kafka-console-producer.sh \
  --bootstrap-server localhost:9092 --topic "$topic" --property parse.key=true --property key.separator='|'
echo "published $type to $topic"
