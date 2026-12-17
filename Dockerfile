# Build da API e geração do banco SQLite oficial
FROM eclipse-temurin:25-jdk AS build

WORKDIR /app

# Copia o projeto para que o Flyway possa executar as migrações
COPY . .

# Gera o banco SQLite usando a configuração oficial do projeto
RUN mkdir -p ./calculadora/db \
    && chmod +x ./mvnw \
    && ./mvnw -B -ntp flyway:migrate \
       -Dflyway.configFiles=./flyway/flyway-pro.conf \
       --batch-mode --errors

# Compila a aplicação sem executar testes de integração nesta etapa
RUN ./mvnw -B -ntp -DskipTests package

# Imagem menor para executar a API
FROM eclipse-temurin:25-jre

WORKDIR /app

# JAR e banco SQLite gerado na etapa de build
COPY --from=build /app/target/api-regime-geral.jar ./api-regime-geral.jar
COPY --from=build /app/calculadora/db/calculadora-pro.db ./calculadora/db/calculadora-pro.db

EXPOSE 8080

# O Render fornece PORT; localmente será usada a porta 8080
ENTRYPOINT ["sh", "-c", "exec java -Dspring.profiles.active=offline -jar /app/api-regime-geral.jar --server.port=${PORT:-8080}"]
