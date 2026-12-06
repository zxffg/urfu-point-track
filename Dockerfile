# 1. сборка проекта
# Убедитесь, что версия 26 совпадает с <java.version> в вашем pom.xml (иначе укажите 21 или 17)
FROM maven:3.9-eclipse-temurin-26 AS build
WORKDIR /app

# кэшируем зависимости отдельно от кода
COPY pom.xml .
RUN mvn dependency:go-offline -B

# копируем код и собираем
COPY src ./src
RUN mvn clean package -DskipTests && \
    find target -maxdepth 1 -name "*.jar" ! -name "original-*.jar" -exec cp {} target/app.jar \;

# 2. легковесный запуск
FROM eclipse-temurin:26-jre-alpine
LABEL authors="vladislav"
WORKDIR /app

COPY --from=build /app/target/app.jar app.jar

ENTRYPOINT ["java", "-Xmx300m", "-jar", "app.jar"]
