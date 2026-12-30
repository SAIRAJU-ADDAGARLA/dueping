FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
ENV TZ=Asia/Kolkata
RUN addgroup -S dueping && adduser -S dueping -G dueping
COPY --from=build /app/target/dueping-backend-*.jar app.jar
RUN chown dueping:dueping app.jar
USER dueping
EXPOSE 8080
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
