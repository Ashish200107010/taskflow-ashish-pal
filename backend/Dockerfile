# Multi-stage build: Maven compile + minimal JRE runtime (no Maven/JDK in final image).
FROM maven:3.9-eclipse-temurin-17-alpine AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -q -ntp dependency:go-offline
COPY src ./src
RUN mvn -q -ntp package -DskipTests

FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S spring && adduser -S spring -G spring
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
# Logback writes to logging.file.path (logs/ → /app/logs); non-root user cannot mkdir under root-owned /app.
RUN mkdir -p /app/logs && chown spring:spring /app/logs
USER spring:spring
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
