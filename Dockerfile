FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY gradlew settings.gradle build.gradle gradle.properties ./
COPY gradle gradle
COPY core core
RUN sed -i "s/include 'core', 'lwjgl3'/include 'core'/" settings.gradle && chmod +x gradlew && ./gradlew --no-daemon -q core:serverJar
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/core/build/libs/BigBluesRevenge-server.jar server.jar
EXPOSE 7777
CMD ["java", "-Xmx200m", "-jar", "server.jar"]
