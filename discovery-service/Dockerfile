FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/discovery-service.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
