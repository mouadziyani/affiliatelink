# étape 1 : compiler le JAR avec Maven (les tests tournent avec mvn verify, pas ici)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml lombok.config ./
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

# étape 2 : une image légère qui contient seulement Java et le JAR
FROM eclipse-temurin:17-jre
WORKDIR /app
# l'application ne tourne pas en root
RUN useradd --system --no-create-home app
COPY --from=build /app/target/*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]