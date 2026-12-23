FROM eclipse-temurin:21-jre

WORKDIR /app

COPY target/ole-orchestrator-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java","-XX:+UseContainerSupport","-jar","app.jar"]