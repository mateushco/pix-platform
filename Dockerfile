FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY pix-domain/pom.xml pix-domain/
COPY pix-api/pom.xml pix-api/
COPY pix-worker/pom.xml pix-worker/
RUN mvn -B -q -DskipTests dependency:go-offline || true
COPY . .
ARG MODULE=pix-api
RUN mvn -B -pl ${MODULE} -am -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
ARG MODULE=pix-api
COPY --from=build /app/${MODULE}/target/${MODULE}-*.jar app.jar
EXPOSE 8080 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
