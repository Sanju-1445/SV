# Multi-stage Docker build for Spring Boot microservices
# Stage 1: Build with Maven
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN apk add --no-cache maven && mvn package -DskipTests -q

# Stage 2: Runtime image (minimal)
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app
RUN addgroup -S svlogics && adduser -S svlogics -G svlogics
COPY --from=builder /app/target/*.jar app.jar
USER svlogics
EXPOSE 8888
ENTRYPOINT ["java", "-jar", "-Djava.security.egd=file:/dev/./urandom", "app.jar"]
