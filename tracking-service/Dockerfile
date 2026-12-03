# syntax=docker/dockerfile:1
FROM gradle:9.7.1-jdk21 AS build
WORKDIR /workspace
ENV GRADLE_USER_HOME=/home/gradle/.gradle
COPY --chown=gradle:gradle . .
RUN --mount=type=cache,id=routemine-gradle,target=/home/gradle/.gradle,sharing=locked,uid=1000,gid=1000 \
    gradle :tracking-service:installDist --no-daemon --max-workers=2

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/tracking-service/build/install/tracking-service/lib/ lib/
USER 10001
EXPOSE 9091
ENTRYPOINT ["java", "-cp", "/app/lib/*", "com.routemine.tracking.TrackingMainKt"]
