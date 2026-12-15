FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle build.gradle gradle.properties ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies > /dev/null
COPY src src
RUN ./gradlew --no-daemon bootJar -x test

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --uid 1001 livedesk && mkdir -p /app/model-cache && chown livedesk /app/model-cache
COPY --from=build /workspace/build/libs/*.jar app.jar
USER livedesk
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
