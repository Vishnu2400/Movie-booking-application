# One Dockerfile for all four services. Pick which one with: --build-arg SERVICE=movie-service
# Step 1: build the jar with Maven
FROM maven:3.9-eclipse-temurin-21 AS build
ARG SERVICE
WORKDIR /src
COPY pom.xml .
COPY user-service/pom.xml user-service/
COPY movie-service/pom.xml movie-service/
COPY booking-service/pom.xml booking-service/
COPY api-gateway/pom.xml api-gateway/
# Download libraries first so Docker can cache them between builds
RUN mvn -B -q -pl ${SERVICE} -am dependency:go-offline -DskipTests || true
COPY . .
RUN mvn -B -q -pl ${SERVICE} -am package -DskipTests

# Step 2: small image that only has Java and the jar
FROM eclipse-temurin:21-jre
ARG SERVICE
RUN groupadd --system app && useradd --system --gid app app \
    && mkdir -p /app/data/posters && chown -R app:app /app
WORKDIR /app
COPY --from=build /src/${SERVICE}/target/app.jar app.jar
USER app
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
