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
# Tuned for 512 MB free-tier containers: SerialGC + C1-only compilation + bounded heap/metaspace/stacks
# keeps RSS well under 512 MB and speeds up cold starts significantly.
CMD ["sh", "-c", "exec java -XX:+UseSerialGC -Xms64m -Xmx224m -XX:MaxMetaspaceSize=160m -XX:ReservedCodeCacheSize=32m -XX:+TieredCompilation -XX:TieredStopAtLevel=1 -Xss512k -Djava.security.egd=file:/dev/./urandom -jar app.jar --server.port=${PORT:-8080} --server.tomcat.threads.max=32 --spring.datasource.hikari.maximum-pool-size=5 --spring.datasource.hikari.minimum-idle=1"]
