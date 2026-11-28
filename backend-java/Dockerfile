# ---------------------------------------------------------------------------
# Imagem do Back-end (so o Java).
#
# O deploy oficial e o da aula (Azure App Service + GitHub Actions), que nao usa
# Docker. A imagem fica para quem quiser rodar a API em container. O Python agora
# e um servico separado (analytics-python, FastAPI): passe ETL_URL apontando para
# ele.
#
#   docker build -f backend-java/Dockerfile -t cti-insights-api .
# ---------------------------------------------------------------------------

# --------------------------- etapa 1: compilar -----------------------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# baixa as dependencias antes do codigo: a camada fica em cache entre builds
COPY backend-java/pom.xml .
RUN mvn -B -q dependency:go-offline

COPY backend-java/src ./src
RUN mvn -B -q clean package -DskipTests

# --------------------------- etapa 2: executar -----------------------------
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/*.jar /app/app.jar

ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
