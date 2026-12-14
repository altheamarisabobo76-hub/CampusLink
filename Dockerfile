# ---------------------------------------------------------------------------
# CampusLink production image
# Builds the Spring Boot backend and ships the static frontend with it.
# ---------------------------------------------------------------------------

FROM maven:3.9.16-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY backend backend
RUN mvn -f backend/pom.xml -q -B -DskipTests package

# ---------------------------------------------------------------------------
# Runtime image
# ---------------------------------------------------------------------------
FROM eclipse-temurin:25-jre

RUN groupadd --system campuslink && useradd --system --gid campuslink campuslink

WORKDIR /app
COPY --from=build /workspace/backend/target/campuslink-backend-1.0.0.jar /app/app.jar
COPY frontend /app/frontend

ENV CAMPUSLINK_FRONTEND_DIR=/app/frontend
ENV CAMPUSLINK_DDL_AUTO=update
ENV CAMPUSLINK_RABBIT_ENABLED=false
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"

USER campuslink
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
