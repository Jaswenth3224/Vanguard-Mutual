FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
RUN mvn -B -DskipTests clean package -pl policy-service -am

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/policy-service/target/policy-service-1.0.0.jar policy-service/target/policy-service-1.0.0.jar
CMD ["java", "-jar", "policy-service/target/policy-service-1.0.0.jar"]
