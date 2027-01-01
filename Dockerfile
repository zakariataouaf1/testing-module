# Stage 1: compile the project and run the unit tests
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY config ./config
COPY src ./src
# The cache keeps the Maven libraries between two builds
RUN --mount=type=cache,target=/root/.m2 mvn -B clean package

# Stage 2: light image with only Java and the application
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S -g 10001 stockflow && adduser -S -u 10001 -G stockflow stockflow
COPY --from=build /build/target/stockflow.jar app.jar
# Never run as root
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
