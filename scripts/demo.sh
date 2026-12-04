#!/usr/bin/env bash
# 면접 데모: 구독 Saga 시나리오 3가지를 게이트웨이(8080)로 실행한다.
# 사용: docker compose up -d --build 후 scripts/demo.sh  (Windows는 Git Bash)
set -euo pipefail
GW=${GW:-http://localhost:8080}
MEMBER=${MEMBER:-demo-$RANDOM}
# 응답 없는 서비스에서 무한정 멈추지 않도록 모든 요청에 15초 제한을 둔다
curl() { command curl --max-time 15 "$@"; }

subscribe() {  # $1=planId $2=months → subscriptionId
  local body
  body=$(curl -s -H "X-Member-Id: $MEMBER" -H 'Content-Type: application/json' \
       -d "{\"planId\":\"$1\",\"months\":$2}" "$GW/api/subscriptions")
  case "$body" in
    *subscriptionId*) echo "$body" | sed -E 's/.*"subscriptionId":"([^"]+)".*/\1/' ;;
    *) echo "  ! 구독 신청 실패: ${body:-응답 없음}" >&2; exit 1 ;;
  esac
}
status_of() { curl -s "$GW/api/subscriptions/$1" | sed -nE 's/.*"status":"([A-Z]+)".*/\1/p'; }
wait_for() {   # $1=subscriptionId $2=기대 상태
  for _ in $(seq 1 30); do [ "$(status_of "$1")" = "$2" ] && return 0; sleep 1; done
  echo "  ! $2 상태가 되지 않았습니다 (현재: $(status_of "$1"))"; return 1
}
show() { curl -s "$GW/api/subscriptions/$1"; echo; }
title() { printf '\n\033[1m== %s ==\033[0m\n' "$1"; }

title "준비 확인: 게이트웨이와 서비스 3개가 응답할 때까지 기다림 (최대 3분)"
ready() {
  curl -sf "$GW/api/plans" >/dev/null && curl -sf "$GW/api/vehicles" >/dev/null \
    && curl -sf "$GW/api/payments?subscriptionId=ping" >/dev/null
}
for i in $(seq 1 36); do
  ready && break
  [ "$i" = 36 ] && { echo "  ! 3분이 지나도 준비되지 않았습니다."
    echo "    docker compose ps 와 docker compose logs --tail 40 <서비스명> 으로 상태를 확인하세요."
    echo "    게이트웨이 응답: $(curl -s -o /dev/null -w '%{http_code}' "$GW/api/plans")"; exit 1; }
  printf '.'; sleep 5
done
echo " 준비 완료"

title "구독 플랜"
curl -s "$GW/api/plans"; echo

title "시나리오 1. 정상 흐름: 전기차 3개월 → 결제 → 차량 배정 → ACTIVE → 해지"
S1=$(subscribe PLAN-EV 3); echo "구독 ID: $S1"
wait_for "$S1" ACTIVE && show "$S1"
echo "결제 내역:"; curl -s "$GW/api/payments?subscriptionId=$S1"; echo
curl -sf -X POST -H "X-Member-Id: $MEMBER" "$GW/api/subscriptions/$S1/terminate" >/dev/null
wait_for "$S1" TERMINATED && echo "해지 완료 → 차량 반납됨"

title "시나리오 2. 결제 실패 보상: 중형 SUV 12개월 (1,068만 원 > 한도 1,000만 원)"
S2=$(subscribe PLAN-SUV 12); echo "구독 ID: $S2"
wait_for "$S2" CANCELLED && show "$S2"

title "시나리오 3. 차량 부족 보상: SUV는 1대뿐, 두 건을 연달아 신청"
S3=$(subscribe PLAN-SUV 3); S4=$(subscribe PLAN-SUV 3); echo "구독 ID: $S3, $S4"
for _ in $(seq 1 30); do a=$(status_of "$S3"); b=$(status_of "$S4")
  [[ "$a$b" == *ACTIVE* && "$a$b" == *CANCELLED* ]] && break; sleep 1; done
for s in "$S3" "$S4"; do show "$s"; done
sleep 2
echo "취소된 구독의 결제 내역 (REFUNDED 기대):"
for s in "$S3" "$S4"; do [ "$(status_of "$s")" = CANCELLED ] && curl -s "$GW/api/payments?subscriptionId=$s" && echo; done

title "캐시 확인: 해지로 조회 모델이 바뀌면 캐시가 비워지고, 다시 두 번 조회하면 MISS → HIT"
ACTIVE_ONE=$([ "$(status_of "$S3")" = ACTIVE ] && echo "$S3" || echo "$S4")
curl -sf -X POST -H "X-Member-Id: $MEMBER" "$GW/api/subscriptions/$ACTIVE_ONE/terminate" >/dev/null
sleep 3
for _ in 1 2; do curl -s -D - "$GW/api/subscriptions/$ACTIVE_ONE" | grep -iE '^x-cache|"status"' | sed -E 's/.*"status":"([A-Z]+)".*/  status: \1/'; done

title "차량 현황"
curl -s "$GW/api/vehicles"; echo
