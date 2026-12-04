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
# 데모 PC 한 대에서 JVM 7개를 같이 띄우므로 힙을 작게 고정한다. 필요하면 compose에서 JAVA_OPTS로 바꾼다.
ENV JAVA_OPTS="-Xms64m -Xmx256m -XX:MaxMetaspaceSize=192m -Xss512k -XX:+UseSerialGC -XX:TieredStopAtLevel=1"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
