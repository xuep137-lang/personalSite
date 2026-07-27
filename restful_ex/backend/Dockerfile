FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline
COPY src ./src
# Replace db.properties with production version
RUN cp src/main/resources/db-prod.properties src/main/resources/db.properties
RUN mvn package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
RUN mkdir -p uploads
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
