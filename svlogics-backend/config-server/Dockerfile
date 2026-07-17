# ── Build stage ───────────────────────────────────────────────────────────────
FROM maven:3.9.6-eclipse-temurin-21-alpine AS builder
WORKDIR /app
# Copy pom first — layer is cached unless pom.xml changes
COPY pom.xml .
# Download deps separately for cache, with retry on failure
RUN mvn dependency:resolve -q --batch-mode || mvn dependency:resolve -q --batch-mode
COPY src ./src
RUN mvn package -DskipTests -q --batch-mode

# ── Runtime stage ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine AS runtime
RUN apk add --no-cache curl
WORKDIR /app
RUN addgroup -S svlogics && adduser -S svlogics -G svlogics
COPY --from=builder /app/target/*.jar app.jar
USER svlogics
EXPOSE 8888
ENTRYPOINT ["java", "-jar", "-Djava.security.egd=file:/dev/./urandom", "app.jar"]
