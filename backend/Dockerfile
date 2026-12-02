# syntax=docker/dockerfile:1

# Build do JAR. O contexto é a pasta backend/ (definida no render.yaml).
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /build

COPY pom.xml .
COPY src ./src
RUN mvn -B -q -Dmaven.test.skip=true package

# Runtime enxuto, sem Maven e sem código-fonte.
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN groupadd --system spring && useradd --system --gid spring spring
COPY --from=build /build/target/*.jar app.jar
USER spring

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
