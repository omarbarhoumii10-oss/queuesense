# ---- Stage 1: build the JAR with Maven ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Download dependencies first. This layer stays cached
# as long as pom.xml does not change, so rebuilds are fast.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
# Tests run with "mvn test" before pushing, not inside the image build.
RUN mvn -B -q package -DskipTests && cp target/*.jar app.jar

# ---- Stage 2: small runtime image, JRE only ----
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Do not run the app as root
RUN addgroup -S spring && adduser -S spring -G spring
USER spring

COPY --from=build /app/app.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
