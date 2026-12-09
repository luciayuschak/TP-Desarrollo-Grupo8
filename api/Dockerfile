FROM maven:3.9.12-eclipse-temurin-25 AS fuentes
WORKDIR /app
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src ./src

FROM fuentes AS compilacion
RUN DAO_INTEGRACION=false mvn -B -ntp clean verify

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=compilacion /app/target/tp-deso-api-1.0-SNAPSHOT.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
