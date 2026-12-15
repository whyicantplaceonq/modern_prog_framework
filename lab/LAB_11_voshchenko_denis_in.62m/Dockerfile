# ====== build stage ======
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY core/pom.xml core/pom.xml
COPY persistence/pom.xml persistence/pom.xml
COPY web/pom.xml web/pom.xml
RUN mvn -B -q dependency:go-offline

COPY core core
COPY persistence persistence
COPY web web
# Тести виконує CI (потрібна PostgreSQL); образ збирається з уже перевіреного коду
RUN mvn -pl web -am -B package -DskipTests

# ====== runtime stage ======
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /app/web/target/web-*.jar app.jar
USER app
EXPOSE 8080
# Render передає порт у змінній PORT (див. server.port у application.properties)
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
