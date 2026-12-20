FROM eclipse-temurin:21-jre
WORKDIR /app
COPY SpendSense.jar .
EXPOSE 8080
ENTRYPOINT ["java","-jar","SpendSense.jar","--server.address=0.0.0.0"]
