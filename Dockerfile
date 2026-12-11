# Build and test on the same Java version targeted by pom.xml.
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml ./
COPY src ./src
RUN mvn --batch-mode --no-transfer-progress clean verify

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN groupadd --system interviewiq \
    && useradd --system --gid interviewiq --home-dir /app interviewiq \
    && mkdir -p /var/data/uploads \
    && chown -R interviewiq:interviewiq /app /var/data
COPY --from=build --chown=interviewiq:interviewiq /build/target/interviewiq-ai-0.0.1-SNAPSHOT.jar /app/app.jar
USER interviewiq
ENV SPRING_PROFILES_ACTIVE=prod
ENV UPLOAD_DIRECTORY=/var/data/uploads
EXPOSE 10000
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
