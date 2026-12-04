# 모든 Spring Boot 모듈이 같이 쓰는 멀티 스테이지 Dockerfile
# 사용: docker build --build-arg MODULE=subscription-service .
FROM gradle:8.14.3-jdk21 AS build
WORKDIR /workspace
COPY . .
ARG MODULE
RUN gradle :${MODULE}:bootJar --no-daemon -q

FROM eclipse-temurin:21-jre
WORKDIR /app
ARG MODULE
COPY --from=build /workspace/${MODULE}/build/libs/${MODULE}-*.jar app.jar
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
