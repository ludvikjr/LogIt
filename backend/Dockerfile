# Backend image, published to GitHub Container Registry by .github/workflows/backend.yml.
# Build context is the repository root, because the build reads shared/common-passwords.txt:
#   docker build -f backend/Dockerfile -t logit-backend .
# All configuration comes from environment variables (see .env.example); no secrets are baked in.

FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY shared/ shared/
COPY backend/ backend/
WORKDIR /workspace/backend
RUN ./gradlew bootJar --no-daemon

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 --no-create-home logit
WORKDIR /app
COPY --from=build /workspace/backend/build/libs/logit-backend.jar app.jar
USER logit
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
