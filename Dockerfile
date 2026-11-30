FROM eclipse-temurin:21-jdk AS build
WORKDIR /build
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN chmod +x mvnw && ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system erp && useradd --system --gid erp erp
COPY --from=build --chown=erp:erp /build/target/erp-gestao-*.jar /app/app.jar
USER erp
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
