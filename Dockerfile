FROM node:26-alpine AS frontend
WORKDIR /workspace/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY openapi ../openapi
COPY frontend ./
RUN npm run build

FROM maven:3.10-eclipse-temurin-27 AS build
WORKDIR /workspace
COPY pom.xml lombok.config ./
COPY openapi ./openapi
COPY src ./src
COPY --from=frontend /workspace/frontend/dist ./src/main/resources/static
RUN mvn package -DskipTests

FROM eclipse-temurin:27-jre-alpine
WORKDIR /app
COPY --from=build /workspace/target/*.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
