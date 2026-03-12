FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Copy the fat jar produced by sbt-assembly.
COPY target/scala-2.13/fd-payment-api-assembly.jar /app/fd-payment-api.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/fd-payment-api.jar"]
