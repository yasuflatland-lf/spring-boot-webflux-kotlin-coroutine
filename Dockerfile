# Container in which to build the application
FROM gradle:9.9.4-jdk25 AS builder

# Copy the source code into the builder container
WORKDIR /app
COPY . .

# Build the application in the builder container
RUN gradle clean bootJar

# Container in which to run the application
FROM eclipse-temurin:25.0.5.1_2-jdk-ubi10-minimal
WORKDIR /app

# Copy the jar from the builder container into the run container
COPY --from=builder /app/build/libs/spring-boot-webflux-kotlin-coroutine-*.jar spring-boot-webflux-kotlin-coroutine.jar

# Copy run shell
COPY run.sh .
RUN chmod +x ./run.sh
RUN mkdir -p /app/logs && chown -R 1001:0 /app
USER 1001

# Run the application
EXPOSE 8080

CMD ["./run.sh"]
