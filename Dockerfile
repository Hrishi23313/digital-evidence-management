# Stage 1: Build Spring Boot JAR using Maven
FROM maven:3.9.9-eclipse-temurin-17-alpine AS builder
WORKDIR /build

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: Minimal non-root JRE runtime
FROM eclipse-temurin:17-jre-alpine AS runtime
WORKDIR /app

RUN apk update && apk upgrade --no-cache \
&&addgroup -g 1001 -S dems && adduser -u 1001 -S dems -G dems \
    && mkdir -p /var/dems/evidence \
    && chown -R dems:dems /app /var/dems

COPY --from=builder --chown=dems:dems /build/target/digital-evidence-management-1.0.0.jar app.jar

USER 1001
EXPOSE 8080

ENV EVIDENCE_STORAGE_PATH=/var/dems/evidence
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
