FROM gradle:8.14.5-jdk21 AS build
WORKDIR /src
COPY . .
RUN gradle :server:installDist --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/server/build/install/easyweather-server /app
EXPOSE 8080
ENV PORT=8080
CMD ["/app/bin/easyweather-server"]
