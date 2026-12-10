FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/gateway-service.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
