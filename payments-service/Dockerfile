FROM gradle:jdk21 AS builder
WORKDIR /app
COPY build.gradle.kts settings.gradle.kts ./
COPY api-gateway/build.gradle.kts api-gateway/
COPY orders-service/build.gradle.kts orders-service/
COPY payments-service/build.gradle.kts payments-service/

# Cache dependencies
RUN gradle dependencies --no-daemon

# Copy source and build
COPY payments-service/src payments-service/src
RUN gradle :payments-service:bootJar --no-daemon

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /app/payments-service/build/libs/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
