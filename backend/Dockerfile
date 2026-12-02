# Build context = repository root (the folder containing the parent pom.xml)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY backend/pom.xml backend/pom.xml
# frontend module is listed in the parent pom, so its pom must exist; sources are not needed
COPY frontend/pom.xml frontend/pom.xml
COPY backend/src backend/src
RUN mvn -q -pl backend -am -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/backend/target/*.jar app.jar
ENV JAVA_OPTS="-Xmx350m"
EXPOSE 8080
CMD ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
