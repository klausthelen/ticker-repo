# ── Stage 1: Build ────────────────────────────────────────────────────────────
FROM gradle:8.14-jdk17 AS builder

WORKDIR /workspace

# Copy dependency descriptors first to leverage Docker layer caching.
COPY build.gradle settings.gradle ./
COPY gradle ./gradle

# Pre-fetch dependencies without compiling application sources.
RUN gradle dependencies --no-daemon --quiet || true

# Copy the full source tree and assemble the executable JAR.
COPY src ./src
RUN gradle bootJar --no-daemon --no-build-cache -q

# ── Stage 2: Runtime ──────────────────────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine AS runtime

# Create a non-root user for running the application.
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

# Copy only the assembled JAR from the build stage.
COPY --from=builder /workspace/build/libs/*.jar app.jar

RUN chown appuser:appgroup app.jar

USER appuser

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
