# ── Stage 1: Build ────────────────────────────────────────────────────────────
FROM gradle:8.14-jdk17 AS builder

WORKDIR /workspace

# Copy dependency descriptors first to leverage Docker layer caching.
COPY build.gradle settings.gradle ./
COPY gradle ./gradle

# Pre-fetch dependencies without compiling application sources.
RUN gradle dependencies --no-daemon --quiet \
    -Dorg.gradle.jvmargs="-Xmx512m -Xms256m" || true

# Copy the full source tree and assemble the executable JAR.
COPY src ./src
RUN gradle bootJar --no-daemon --no-build-cache -q \
    -Dorg.gradle.jvmargs="-Xmx512m -Xms256m"

# ── Stage 2: Runtime ──────────────────────────────────────────────────────────
FROM eclipse-temurin:17-jre-jammy AS runtime

# Create a non-root user for running the application.
RUN groupadd -r appgroup && useradd -r -g appgroup appuser

WORKDIR /app

# Copy only the assembled JAR from the build stage.
COPY --from=builder /workspace/build/libs/*.jar app.jar

RUN chown appuser:appgroup app.jar

USER appuser

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
