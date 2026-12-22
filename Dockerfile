FROM maven:3.10-eclipse-temurin-27 AS build
WORKDIR /workspace
COPY pom.xml lombok.config ./
COPY openapi ./openapi
COPY src ./src
RUN mvn package -DskipTests

FROM eclipse-temurin:27-jre-alpine
WORKDIR /app
COPY --from=build /workspace/target/*.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
