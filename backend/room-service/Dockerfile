FROM maven:3.9.11-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml ./
COPY common/pom.xml common/pom.xml
COPY room-service/pom.xml room-service/pom.xml
COPY common/src/ common/src/
COPY room-service/src/ room-service/src/
# Build common and this service without requiring sibling sources.
RUN --mount=type=cache,id=stayviet-maven,target=/root/.m2,sharing=locked \
    sed -i -E 's#<module>[[:space:]]*(booking-service|user-service|notification-service)[[:space:]]*</module>##g' pom.xml && \
    mvn --batch-mode --no-transfer-progress -Dstyle.color=never -pl room-service -am verify

FROM eclipse-temurin:17-jre-jammy AS runtime
WORKDIR /app
COPY --from=build --chown=10001:10001 /workspace/room-service/target/room-service-*.jar /app/service.jar
USER 10001:10001
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "/app/service.jar"]
