# ---------------------------------------------------------------------------
# Imagem do Back-end publicada no Render.
#
# Contexto de build: backend-java/. O Java acessa o FastAPI por HTTP.
#   docker build -t cti-insights-api ./backend-java
# ---------------------------------------------------------------------------

# --------------------------- etapa 1: compilar -----------------------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# baixa as dependencias antes do codigo: a camada fica em cache entre deploys
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q clean package -DskipTests

# --------------------------- etapa 2: executar -----------------------------
FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /build/target/*.jar /app/app.jar

# caminhos que o application.properties le por variavel de ambiente
ENV ANALYTICS_REQUIRE_ETL=true \
    UPLOAD_DIR=/app/uploads \
    PORT=8080

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
