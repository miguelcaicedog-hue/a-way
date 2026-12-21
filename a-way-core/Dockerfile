FROM maven:3.9.11-eclipse-temurin-11 AS build
WORKDIR /src
ARG BUILD_NUMBER=1
ARG OFFLINE_BUILD=0
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 \
    if [ "$OFFLINE_BUILD" = "1" ]; then \
      mvn -o -B -DskipTests dependency:go-offline; \
    else \
      mvn -o -B -DskipTests dependency:go-offline || mvn -B -DskipTests dependency:go-offline; \
    fi
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    if [ "$OFFLINE_BUILD" = "1" ]; then \
      mvn -o -B -DskipTests "-Dbuild.number=${BUILD_NUMBER}" package; \
    else \
      mvn -o -B -DskipTests "-Dbuild.number=${BUILD_NUMBER}" package \
        || mvn -B -DskipTests "-Dbuild.number=${BUILD_NUMBER}" package; \
    fi

FROM tomcat:9.0-jdk11-temurin
# CLI mínimo para `docker exec` hacia away-ffmpeg (socket montado en runtime).
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl ca-certificates \
    && curl -fsSL https://download.docker.com/linux/static/stable/x86_64/docker-27.3.1.tgz \
      | tar -xz --strip-components=1 -C /usr/local/bin docker/docker \
    && apt-get purge -y --auto-remove curl \
    && rm -rf /var/lib/apt/lists/*
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /src/target/a-way-core.war /usr/local/tomcat/webapps/ROOT.war
EXPOSE 8080
