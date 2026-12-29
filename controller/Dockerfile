# Build from the repository root: docker build -f controller/Dockerfile .
FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY model/pom.xml model/
COPY controller/pom.xml controller/
COPY model/src model/src
COPY controller/src controller/src
# The tests need PostgreSQL and already run in CI.
RUN ./mvnw --batch-mode -q package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system passage && mkdir -p /data/documents && chown passage /data/documents
COPY --from=build /src/controller/target/controller-*.jar app.jar
USER passage
ENV DOCUMENT_STORAGE_DIR=/data/documents
EXPOSE 8080
# Hosts such as Render and Railway choose the port through PORT.
CMD ["sh", "-c", "exec java -XX:MaxRAMPercentage=75 -jar app.jar --server.port=${PORT:-8080}"]
