# syntax=docker/dockerfile:1
# Dockerfile - Les Délices du Pays (backend Spring Boot 4 / Java 21)
# Build reproductible : Maven est fourni par l'image, aucun wrapper local requis.
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /app
COPY pom.xml ./
COPY src ./src
# Cache BuildKit du dépôt Maven : accélère les rebuilds sans dépendre du cache de couches
RUN --mount=type=cache,target=/root/.m2 mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
EXPOSE 8080
# Healthcheck utilisable aussi hors Docker Compose
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD curl -fsS http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
