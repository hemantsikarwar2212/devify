# ==============================================================================
# Multi-stage Dockerfile for Devify Backend (Root entrypoint)
# ==============================================================================

# Stage 1: Build devify-auth-starter and devify-backend
FROM maven:3.9.9-eclipse-temurin-17-alpine AS builder
WORKDIR /build

# 1. Copy POM files first for layer caching
COPY main/backend/devify-auth-starter/pom.xml ./devify-auth-starter/pom.xml
COPY main/backend/devify-backend/pom.xml ./devify-backend/pom.xml

# 2. Build and install reusable starter into container's local .m2 cache
COPY main/backend/devify-auth-starter/src ./devify-auth-starter/src
RUN mvn -f devify-auth-starter/pom.xml clean install -DskipTests

# 3. Package consumer backend into executable fat JAR
COPY main/backend/devify-backend/src ./devify-backend/src
RUN mvn -f devify-backend/pom.xml clean package -DskipTests

# ==============================================================================
# Stage 2: Minimal, secure JRE runtime
# ==============================================================================
FROM eclipse-temurin:17-jre-alpine AS runner
WORKDIR /app

# Run as dedicated non-root service account
RUN addgroup -S devify && adduser -S devify -G devify
USER devify

# Copy executable fat JAR from builder
COPY --from=builder --chown=devify:devify /build/devify-backend/target/*.jar app.jar

ENV PORT=8080 \
    JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

EXPOSE 8080

# Native health check against Devify /health endpoint
HEALTHCHECK --interval=30s --timeout=5s --start-period=25s --retries=3 \
  CMD wget -q --spider http://localhost:${PORT:-8080}/health || exit 1

# Graceful signal handling: exec replaces shell PID 1 to propagate SIGTERM directly to the JVM
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
