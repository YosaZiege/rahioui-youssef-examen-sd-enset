FROM eclipse-temurin:17-jre-alpine
ARG MODULE
WORKDIR /app
COPY ${MODULE}/target/*-SNAPSHOT.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
