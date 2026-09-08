# ==============================================================================
# Multi-stage Dockerfile for Devify Backend
# ==============================================================================

# Stage 1: Build devify-auth-starter and devify-backend
FROM maven:3.9.9-eclipse-temurin-17-alpine AS builder
WORKDIR /build

# 1. Build and install reusable starter into container's local .m2 cache
COPY main/backend/devify-auth-starter ./devify-auth-starter
RUN cd devify-auth-starter && mvn clean install -DskipTests

# 2. Package consumer backend into executable fat JAR
COPY main/backend/devify-backend ./devify-backend
RUN cd devify-backend && mvn clean package -DskipTests

# ==============================================================================
# Stage 2: Minimal, secure JRE runtime
# ==============================================================================
FROM eclipse-temurin:17-jre-alpine AS runner
WORKDIR /app

# Run as non-root user
RUN addgroup -S devify && adduser -S devify -G devify
USER devify

# Copy executable jar from builder
COPY --from=builder --chown=devify:devify /build/devify-backend/target/*.jar app.jar

EXPOSE 8080

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
