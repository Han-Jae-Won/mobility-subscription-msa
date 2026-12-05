# 차량 구독 서비스 MSA 데모

차량 구독 한 건이 **신청 → 결제 → 차량 배정 → 이용 시작**까지 서비스 4개를 거쳐 끝나는 흐름을 보여주는 데모입니다.
DDD, CQRS, 헥사고날 아키텍처, Kafka 기반 코레오그래피 Saga를 적용합니다.

설계 문서: [차량 구독 서비스 MSA 설계 (1단계)](https://claude.ai/artifact/Ph4UuJzpmnQCiSApAKjoeH)

## 기술 스택

| 영역 | 선택 |
| --- | --- |
| 언어, 프레임워크 | Java 21, Spring Boot 4.2.0 |
| Spring Cloud | 2026.0.0 (Eureka, Gateway) |
| 메시징 | Apache Kafka 4.1 (KRaft) |
| 저장소 | MongoDB 8.0 (단일 노드 레플리카셋), Redis 8 |
| 빌드, 실행 | Gradle 멀티모듈, Docker Compose |

## 모듈

| 모듈 | 포트 | 역할 |
| --- | --- | --- |
| discovery-server | 8761 | Eureka 서비스 레지스트리 |
| api-gateway | 8080 | Spring Cloud Gateway, 단일 진입점 |
| subscription-service | 8081 | 구독 플랜, 구독 생명주기, 조회 모델 (CQRS) |
| payment-service | 8082 | 결제 승인, 실패, 환불 (가짜 PG) |
| vehicle-service | 8083 | 차량 재고, 배정, 반납 (Redis 분산 락) |
| member-service | 8084 | 회원 정보 |
| event-monitor | 8085 | 이벤트 흐름 모니터 UI, 시나리오 시뮬레이터 |
| common-events | - | 서비스 간 공유 이벤트 스키마 (순수 자바) |

각 서비스는 같은 헥사고날 패키지 구조를 따릅니다.

```
com.mobility.<service>
├── domain/                     # 순수 자바: 애그리거트, 값 객체, 도메인 이벤트
├── application/
│   ├── port/in/                # 유스케이스 인터페이스
│   ├── port/out/               # 저장, 이벤트 발행 포트
│   └── service/                # 유스케이스 구현
└── adapter/
    ├── in/web/                 # REST 컨트롤러
    ├── in/messaging/           # Kafka 리스너
    ├── out/persistence/        # MongoDB
    └── out/messaging/          # Outbox, Kafka 발행
```

## 실행 방법

필요한 것: Docker Desktop (Windows는 WSL2 백엔드 권장), Git. JDK는 Docker 안에서 빌드하므로 없어도 됩니다.

```powershell
cd D:\
git clone https://github.com/Han-Jae-Won/mobility-subscription-msa.git prj
cd prj
docker compose up -d --build
```

처음 빌드는 의존성 다운로드 때문에 몇 분 걸립니다. 이미지 7개가 Gradle 빌드 한 번의 결과를 나눠 쓰고, 의존성은 Docker 빌드 캐시에 남아서 다음 빌드부터는 다시 받지 않습니다.

빌드 시간을 줄이는 방법

| 상황 | 명령 |
| --- | --- |
| 코드가 바뀌지 않았을 때 (다시 띄우기만) | `docker compose up -d` (빌드 없음) |
| 서비스 하나만 고쳤을 때 | `docker compose up -d --build event-monitor` |
| 코드를 받은 뒤 전체 반영 | `docker compose up -d --build` |

> Windows에서는 `localhost` 대신 `127.0.0.1`을 쓰세요. `localhost`가 IPv6(`::1`)로 연결되면 Docker Desktop의 포트 전달에서 응답 없이 멈추는 경우가 있습니다. 모두 뜨면 확인합니다.

| 확인할 것 | 주소 |
| --- | --- |
| Eureka 대시보드 (서비스 5개 등록) | http://127.0.0.1:8761 |
| 게이트웨이 경유 플랜 목록 | http://127.0.0.1:8080/api/plans |
| 이벤트 흐름 모니터 | http://127.0.0.1:8085 |
| Kafka UI | http://127.0.0.1:8090 |
| 구독 서비스 Swagger | http://127.0.0.1:8081/swagger-ui.html |

```powershell
curl http://127.0.0.1:8080/api/plans
curl http://127.0.0.1:8080/api/vehicles
curl http://127.0.0.1:8080/api/member/status
```

## 이벤트 흐름 모니터 (시뮬레이터 + UI)

브라우저에서 http://127.0.0.1:8085 를 엽니다. Kafka 토픽 3개를 모두 구독해서 이벤트를 SSE로 화면에 실시간으로 보냅니다.

- 왼쪽 **시나리오 시뮬레이터**: 버튼 하나로 정상 흐름, 결제 실패 보상, 차량 부족 보상을 실행합니다. 게이트웨이를 거쳐 실제 API를 호출합니다.
- **직접 신청**: 플랜, 개월 수, 회원 ID를 골라 구독을 신청합니다.
- **구독별 이벤트 흐름**: 구독 하나가 카드 하나입니다. 구독(파랑), 결제(초록), 차량(주황) 레인에 이벤트가 발생 순서대로 번호와 화살표로 이어집니다. 보상, 실패 이벤트는 빨간 점선입니다. ACTIVE 카드의 **해지** 버튼으로 해지 흐름도 볼 수 있습니다.
- **차량 현황**: 배정, 반납이 바로 반영됩니다.
- **이벤트 로그**: 토픽, 파티션/오프셋, 메시지 키(구독 ID)를 보여주고, 행을 누르면 이벤트 JSON이 보입니다. 카드를 누르면 그 구독의 로그만 남습니다.

상단의 **개발자 가이드** 버튼(http://127.0.0.1:8085/guide)은 신규 개발자용 코드 템플릿 안내 페이지입니다. 헥사고날 패키지 구조, 애그리거트, 포트/어댑터, CQRS, Outbox 발행, 멱등 소비, Mongo/Redis 어댑터, Gradle/Eureka/Gateway/docker-compose 등록을 회원 서비스 예시 코드로 보여주고, 각 단계에서 지금 저장소의 실제 파일을 바로 열어 볼 수 있습니다. 실제 코드는 event-monitor를 빌드할 때 다른 모듈의 소스를 같이 묶어서 보여주므로 항상 현재 코드와 같습니다.

상단의 **아키텍처** 버튼(http://127.0.0.1:8085/architecture)은 Application Architect 관점의 설명서입니다. 컨테이너 구성, 이벤트 계약, Saga 시퀀스(시나리오 4개), 데이터 일관성 장치, CQRS/Redis, 헥사고날 구조, 핵심 결정 기록(ADR 9개), 장애 시나리오, 리스크와 로드맵, 면접 예상 질문을 다이어그램과 함께 정리했고, 설명마다 근거가 되는 실제 코드를 열어 볼 수 있습니다.

모니터는 소비 그룹 id를 실행마다 새로 만들고 처음부터(earliest) 읽으므로, 다시 띄워도 지난 이벤트가 그대로 보입니다. 다른 서비스의 소비 오프셋에는 영향을 주지 않습니다.

## 면접 데모 (4단계): Saga 시나리오 3가지

```bash
docker compose up -d --build
scripts/demo.sh        # Windows는 Git Bash에서 실행
```

| 시나리오 | 입력 | 결과 |
| --- | --- | --- |
| 1. 정상 흐름 | 전기차 3개월 (237만 원) | 결제 승인 → 아이오닉 5 배정 → ACTIVE → 해지 시 TERMINATED, 차량 반납 |
| 2. 결제 실패 보상 | 중형 SUV 12개월 (1,068만 원) | 가짜 PG 한도(1,000만 원) 초과 → PaymentFailed → CANCELLED |
| 3. 차량 부족 보상 | 중형 SUV 3개월 두 건 연달아 | 한 건 ACTIVE, 다른 한 건은 결제 후 VehicleAssignmentFailed → CANCELLED + 결제 REFUNDED |

마지막으로 캐시 동작(조회 모델이 바뀌면 캐시가 비워지고 MISS → HIT)과 차량 현황을 보여줍니다. 여러 번 실행해도 같은 결과가 나옵니다.

Saga 참여 서비스별 역할

| 서비스 | 받는 이벤트 | 하는 일 | 내는 이벤트 |
| --- | --- | --- | --- |
| 결제 | SubscriptionRequested | 가짜 PG로 승인/거절 | PaymentCompleted / PaymentFailed |
| 결제 | VehicleAssignmentFailed | 환불 (보상) | PaymentRefunded |
| 차량 | SubscriptionRequested | 배정할 차종 등급 기억 | - |
| 차량 | PaymentCompleted | Redis 락 + @Version으로 차량 배정 | VehicleAssigned / VehicleAssignmentFailed |
| 차량 | SubscriptionTerminated | 차량 반납 | - |
| 구독 | Payment*, Vehicle* | 애그리거트 상태 진행, 실패 시 취소 | Subscription* |

데모 데이터: 차량 6대 (소형 3, 전기차 2, SUV 1). 차량 서비스가 처음 뜰 때 자동으로 넣습니다.

## 구독 서비스 단독 데모 (3단계)

`scripts/publish-event.sh`로 결제, 차량 이벤트를 직접 넣어 구독 서비스만 따로 보여줄 수도 있습니다. 4단계 이후에는 결제, 차량 서비스가 같은 이벤트를 자동으로 내므로, 직접 넣을 때는 두 서비스를 멈추고(`docker compose stop payment-service vehicle-service`) 실행하세요.

```bash
# 1. 구독 신청 (202, 비동기)
curl -s -H 'X-Member-Id: member-1' -H 'Content-Type: application/json' \
     -d '{"planId":"PLAN-SUV","months":6}' 127.0.0.1:8080/api/subscriptions
# → {"subscriptionId":"<SID>","status":"REQUESTED"}

# 2. 조회 두 번: 첫 번째 X-Cache: MISS(MongoDB 조회 모델), 두 번째 HIT(Redis)
curl -i 127.0.0.1:8080/api/subscriptions/<SID>

# 3. 결제 완료, 차량 배정 이벤트 → ACTIVE, 이용 기간 시작
scripts/publish-event.sh PaymentCompleted <SID>
scripts/publish-event.sh VehicleAssigned <SID>

# 4. 해지 (본인만 가능, 다른 X-Member-Id는 409)
curl -X POST -H 'X-Member-Id: member-1' 127.0.0.1:8080/api/subscriptions/<SID>/terminate

# 보상 흐름: 결제 실패 → CANCELLED
scripts/publish-event.sh PaymentFailed <SID>
```

구독 서비스 내부 흐름

1. `POST /api/subscriptions` → `Subscription.request()`가 규칙(최소 기간)을 검사하고 `SubscriptionRequested` 도메인 이벤트를 쌓음
2. 애그리거트 저장과 `outbox` 기록이 한 MongoDB 트랜잭션으로 커밋 (Transactional Outbox)
3. `OutboxRelay`가 0.5초마다 미발행 메시지를 `subscription.events`로 발행
4. `ProjectionEventListener`가 이벤트를 받아 `subscription_views`(조회 모델)를 갱신하고 Redis 캐시를 비움
5. 결제, 차량 이벤트는 `SagaEventListener` → `SubscriptionSagaUseCase`로 들어와 상태를 진행. `processed_events`로 중복 수신을 무시 (멱등 소비자)

테스트: `./gradlew test` (전체 22개: 도메인 단위 테스트, 메모리 가짜 포트를 쓴 유스케이스 테스트, 서비스별 ArchUnit 의존 방향 테스트)

종료: `docker compose down` (데이터까지 지우려면 `docker compose down -v`)

### IDE에서 서비스 하나만 실행할 때

인프라만 Docker로 띄우고 서비스는 IntelliJ에서 실행합니다. 기본 설정이 `localhost`를 가리킵니다.

```powershell
docker compose up -d mongodb redis kafka discovery-server
.\gradlew.bat :subscription-service:bootRun
```

## 진행 상황

- [x] 1단계: 도메인, 아키텍처 설계
- [x] 2단계: 멀티모듈 골격, Docker Compose 인프라
- [x] 3단계: 구독 서비스 (DDD 애그리거트, CQRS, Outbox, Redis 캐시)
- [x] 4단계: 결제, 차량 서비스 연동 (Saga), 데모 시나리오
- [x] 이벤트 흐름 모니터, 시나리오 시뮬레이터 UI
- [x] 신규 개발자용 코드 템플릿 가이드 (`/guide`)
- [x] AA 관점 아키텍처 설명서 (`/architecture`)
