FROM eclipse-temurin:25-jre

WORKDIR /app

COPY target/*.jar app.jar

RUN groupadd --gid 1001 app && useradd --uid 1001 --gid app --no-create-home app \
    && chown app:app /app/app.jar

USER app

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
