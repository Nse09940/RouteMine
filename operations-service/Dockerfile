# syntax=docker/dockerfile:1
FROM gradle:9.7.1-jdk21 AS build
WORKDIR /workspace
ENV GRADLE_USER_HOME=/home/gradle/.gradle
COPY --chown=gradle:gradle . .
RUN --mount=type=cache,id=routemine-gradle,target=/home/gradle/.gradle,sharing=locked,uid=1000,gid=1000 \
    gradle :operations-service:bootJar --no-daemon --max-workers=2

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/operations-service/build/libs/operations-service-0.2.0.jar app.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
