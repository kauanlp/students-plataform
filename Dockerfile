# Stage 1 — Build Quarkus fast-jar on JDK 21
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x ./mvnw && ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw package -DskipTests -B

# Stage 2 — Minimal JRE 21 runtime for AWS App Runner / ECS Fargate
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S quarkus && adduser -S quarkus -G quarkus

COPY --from=build --chown=quarkus:quarkus /workspace/target/quarkus-app/lib/ /app/lib/
COPY --from=build --chown=quarkus:quarkus /workspace/target/quarkus-app/*.jar /app/
COPY --from=build --chown=quarkus:quarkus /workspace/target/quarkus-app/app/ /app/app/
COPY --from=build --chown=quarkus:quarkus /workspace/target/quarkus-app/quarkus/ /app/quarkus/

USER quarkus
EXPOSE 8080

ENV JAVA_OPTS_APPEND="-Dquarkus.http.host=0.0.0.0 -Djava.util.logging.manager=org.jboss.logmanager.LogManager"

HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
  CMD wget -qO- http://localhost:8080/q/health/ready || exit 1

ENTRYPOINT ["java", "-jar", "/app/quarkus-run.jar"]
