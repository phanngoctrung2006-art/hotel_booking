FROM maven:3.9.11-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml ./
COPY common/pom.xml common/pom.xml
COPY booking-service/pom.xml booking-service/pom.xml
COPY common/src/ common/src/
COPY booking-service/src/ booking-service/src/
# Build common and this service without requiring sibling sources.
RUN --mount=type=cache,id=stayviet-maven,target=/root/.m2,sharing=locked \
    sed -i -E 's#<module>[[:space:]]*(room-service|user-service|notification-service)[[:space:]]*</module>##g' pom.xml && \
    mvn --batch-mode --no-transfer-progress -Dstyle.color=never -pl booking-service -am verify

FROM eclipse-temurin:17-jre-jammy AS runtime
WORKDIR /app
COPY --from=build --chown=10001:10001 /workspace/booking-service/target/booking-service-*.jar /app/service.jar
USER 10001:10001
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "/app/service.jar"]
