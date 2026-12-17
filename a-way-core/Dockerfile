FROM maven:3.9.11-eclipse-temurin-11 AS build
WORKDIR /src
ARG BUILD_NUMBER=1
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests "-Dbuild.number=${BUILD_NUMBER}" package

FROM tomcat:9.0-jdk11-temurin
RUN apt-get update \
    && apt-get install -y --no-install-recommends ffmpeg \
    && rm -rf /var/lib/apt/lists/*
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /src/target/a-way-core.war /usr/local/tomcat/webapps/ROOT.war
EXPOSE 8080
