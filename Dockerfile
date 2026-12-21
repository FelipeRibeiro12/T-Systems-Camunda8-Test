# syntax=docker/dockerfile:1

FROM maven:3.10.2-eclipse-temurin-27 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
# cache mount keeps the downloaded dependencies between builds without putting them in a layer
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre
RUN useradd --system --no-create-home saferoute
WORKDIR /app
COPY --from=build /build/target/saferoute-camunda-0.1.0.jar app.jar
USER saferoute
EXPOSE 8090
# lets the JVM size its heap from the container limit instead of the host memory
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "-jar", "app.jar"]
