FROM eclipse-temurin:21.0.13.1_2-jdk-noble AS build
ARG MYSQL_CONNECTOR_VERSION=26.10.0
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -C dependency:copy \
    -Dartifact=com.mysql:mysql-connector-j:${MYSQL_CONNECTOR_VERSION} \
    -DoutputDirectory=/workspace/tomcat-lib
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B package -DskipTests

FROM tomcat:11.0.29-jre21-temurin-noble
RUN groupadd --system tomcat \
 && useradd --system --gid tomcat --home-dir /usr/local/tomcat --shell /usr/sbin/nologin tomcat \
 && mkdir -p /usr/local/tomcat/conf/Catalina/localhost \
 && chown -R tomcat:tomcat /usr/local/tomcat/logs /usr/local/tomcat/temp /usr/local/tomcat/work /usr/local/tomcat/webapps
COPY --from=build /workspace/tomcat-lib/ /usr/local/tomcat/lib/
COPY --from=build --chown=tomcat:tomcat /workspace/target/backend.war /usr/local/tomcat/webapps/ROOT.war
USER tomcat
