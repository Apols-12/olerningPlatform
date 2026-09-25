# Stage 1: Cache Gradle dependencies
FROM gradle:8.14.3-jdk AS build

WORKDIR /app

COPY gradle ./gradle
COPY server/build.gradle.kts .
COPY settings.gradle.kts .
COPY gradle.properties .
COPY server/src ./src
COPY server ./server
RUN gradle shadowJar

FROM mosipdev/openjdk-21-jdk
WORKDIR /app

COPY server/src/main/resources ./resources
COPY server ./server
COPY --from=build /app/server/build/libs/server-all.jar .
EXPOSE 5000

CMD ["java", "--enable-native-access=ALL-UNNAMED", "-jar", "server-all.jar"]