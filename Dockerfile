# Runtime image for the surveillance-backend gateway + UI.
#
# Build the boot jar FIRST on the host (surveillance-contracts must be installed in ~/.m2):
#   ./gradlew clean bootJar
# then:
#   docker build -t ghcr.io/keval69kev/surveillance-backend:latest .
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY build/libs/surveillance-backend-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
