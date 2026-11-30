FROM gradle:8.13-jdk17 AS build
WORKDIR /app
COPY . .
ENV SERVER_ONLY=true
RUN chmod +x ./gradlew && ./gradlew :server:installDist --no-daemon

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/server/build/install/server /app/server
EXPOSE 8080
ENTRYPOINT ["/app/server/bin/server"]
