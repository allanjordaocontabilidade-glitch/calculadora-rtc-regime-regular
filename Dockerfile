# Etapa de compilacao: Java 25 + Maven instalado no container
FROM eclipse-temurin:25-jdk AS build

WORKDIR /app

# Instala Maven; o repositorio nao inclui maven-wrapper.jar
RUN apt-get update \
    && apt-get install -y --no-install-recommends maven \
    && rm -rf /var/lib/apt/lists/*

COPY . .

# Prepara o diretorio e gera o banco SQLite pelas migracoes oficiais
RUN mkdir -p ./calculadora/db \
    && mvn -B -ntp -Dflyway.configFiles=./flyway/flyway-pro.conf flyway:migrate

# Compila o JAR. O nome vem de <name>api-regime-geral</name> no pom.xml
RUN mvn -B -ntp -DskipTests package \
    && test -s target/api-regime-geral.jar \
    && test -s calculadora/db/calculadora-pro.db

# Etapa de execucao
FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build /app/target/api-regime-geral.jar /app/api-regime-geral.jar
COPY --from=build /app/calculadora/db/calculadora-pro.db /app/calculadora/db/calculadora-pro.db

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java -Dspring.profiles.active=offline -jar /app/api-regime-geral.jar --server.port=${PORT:-8080}"]
