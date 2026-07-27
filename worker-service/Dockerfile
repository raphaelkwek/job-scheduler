FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
COPY job-common job-common
COPY worker-service worker-service
RUN ./gradlew :worker-service:bootJar --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/worker-service/build/libs/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
