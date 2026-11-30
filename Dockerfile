# Imagem com o Maven já instalado: o build não depende de baixar o Maven pelo wrapper
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml ./
RUN mvn -B dependency:go-offline
COPY src src
RUN mvn -B package -DskipTests

FROM eclipse-temurin:21-jre
# curl atende o HEALTHCHECK; instalado só se a imagem base não o trouxer
RUN command -v curl > /dev/null \
    || (apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*)
RUN useradd --system --no-create-home oficina
WORKDIR /app
COPY --from=build /workspace/target/*.jar app.jar
USER oficina
# A JVM dimensiona o heap pelo limite de memória do contêiner (pod do Kubernetes), não pela máquina
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=3s --start-period=60s --retries=3 \
    CMD curl -fsS http://localhost:8080/actuator/health/liveness || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
