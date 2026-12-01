FROM eclipse-temurin:21.0.13.1_2-jdk-noble AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B package

FROM tomcat:11.0.29-jre21-temurin-noble
RUN groupadd --system tomcat \
 && useradd --system --gid tomcat --home-dir /usr/local/tomcat --shell /usr/sbin/nologin tomcat \
 && mkdir -p /usr/local/tomcat/conf/Catalina/localhost \
 && chown -R tomcat:tomcat /usr/local/tomcat/logs /usr/local/tomcat/temp /usr/local/tomcat/work /usr/local/tomcat/webapps
COPY --from=build --chown=tomcat:tomcat /workspace/target/backend.war /usr/local/tomcat/webapps/ROOT.war
USER tomcat
