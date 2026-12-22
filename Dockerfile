FROM gradle:8-jdk21 AS build
WORKDIR /src
COPY . .
RUN gradle --no-daemon installDist
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/build/install/newpipe-service/ /app/
ENV PORT=8080
EXPOSE 8080
CMD ["/app/bin/newpipe-service"]
