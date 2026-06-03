# Build stage
FROM gradle:8.14-jdk21 AS builder
WORKDIR /app
COPY . .
RUN ./gradlew build -x test

# Runtime stage
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /app/build/libs/*.jar app.jar

# Expose port 1
EXPOSE 8080

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]