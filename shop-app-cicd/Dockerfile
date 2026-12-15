FROM eclipse-temurin:21-jre

ARG JAR_FILE=target/shopping.jar
COPY ${JAR_FILE} app.jar

EXPOSE 9000

ENTRYPOINT ["java", "-jar", "app.jar"]
