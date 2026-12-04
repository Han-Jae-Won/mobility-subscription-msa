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

처음 빌드는 의존성 다운로드 때문에 몇 분 걸립니다. 모두 뜨면 확인합니다.

| 확인할 것 | 주소 |
| --- | --- |
| Eureka 대시보드 (서비스 5개 등록) | http://localhost:8761 |
| 게이트웨이 경유 상태 확인 | http://localhost:8080/api/subscription/status |
| Kafka UI | http://localhost:8090 |
| 구독 서비스 Swagger | http://localhost:8081/swagger-ui.html |

```powershell
curl http://localhost:8080/api/subscription/status
curl http://localhost:8080/api/payment/status
curl http://localhost:8080/api/vehicle/status
curl http://localhost:8080/api/member/status
```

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
- [ ] 3단계: 구독 서비스 (DDD 애그리거트, CQRS, Outbox, Redis 캐시)
- [ ] 4단계: 결제, 차량 서비스 연동 (Saga), 데모 시나리오
