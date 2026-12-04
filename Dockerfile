# syntax=docker/dockerfile:1
# 모든 Spring Boot 모듈이 같이 쓰는 멀티 스테이지 Dockerfile
# 사용: docker build --build-arg MODULE=subscription-service .
#
# 빌드 스테이지는 MODULE과 상관없이 모든 모듈의 jar를 한 번에 만든다.
# 그래서 docker compose가 서비스 7개를 빌드해도 Gradle 빌드는 한 번만 돌고
# 나머지는 같은 스테이지 결과를 재사용한다.
# Gradle 캐시는 BuildKit 캐시 마운트에 남아서 다음 빌드부터 의존성을 다시 받지 않는다.
FROM gradle:8.14.3-jdk21 AS build
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/home/gradle/.gradle,id=mobility-gradle \
    gradle bootJar --no-daemon -q --parallel

FROM eclipse-temurin:21-jre
WORKDIR /app
ARG MODULE
COPY --from=build /workspace/${MODULE}/build/libs/${MODULE}-*.jar app.jar
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
