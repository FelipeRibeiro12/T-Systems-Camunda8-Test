# syntax=docker/dockerfile:1

# build stage: has Maven and the JDK, only used to produce the jar
FROM maven:3.10.0-eclipse-temurin-27 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
# cache mount keeps the downloaded dependencies between builds without putting them in a layer
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests

# runtime stage: only the JRE and the jar, the build tools stay behind
FROM eclipse-temurin:24-jre
RUN useradd --system --no-create-home saferoute
WORKDIR /app
COPY --from=build /build/target/saferoute-camunda-0.1.0.jar app.jar
# no reason for the worker to run as root
USER saferoute
EXPOSE 8090
# lets the JVM size its heap from the container limit instead of the host memory
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "-jar", "app.jar"]
