# Backend image, published to GitHub Container Registry by .github/workflows/backend.yml (main) and
# .github/workflows/release.yml (tags v*, for linux/amd64 and linux/arm64).
# Build context is the repository root, because the build reads shared/common-passwords.txt:
#   docker build -f backend/Dockerfile -t logit-backend .
# All configuration comes from environment variables (see .env.example); no secrets are baked in.

# The jar does not depend on the CPU, so Gradle always runs on the platform of the build machine;
# only the small runtime stage is built for each target platform.
FROM --platform=$BUILDPLATFORM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY shared/ shared/
COPY backend/ backend/
WORKDIR /workspace/backend
RUN ./gradlew bootJar --no-daemon

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 --no-create-home logit \
    && mkdir -p /app/videos && chown logit /app/videos
WORKDIR /app
COPY --from=build /workspace/backend/build/libs/logit-backend.jar app.jar
USER logit
# Exercise videos (010 research R1); mount a volume here so they survive new releases.
ENV LOGIT_VIDEOS_DIR=/app/videos
VOLUME /app/videos
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
    CMD curl -fsS http://localhost:8080/api/v1/legal > /dev/null || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
