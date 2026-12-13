FROM tomee:10.3.0-jre21-ubuntu-webprofile

# Install unzip and curl if not already available
RUN apt-get update && apt-get install -y --no-install-recommends unzip curl && apt-get clean

# Ensure webapps directory is clean and create the ROOT directory
RUN rm -rf /usr/local/tomee/webapps/* && mkdir -p /usr/local/tomee/webapps/ROOT

# Copy the WAR file, unzip it to ROOT directory, and then remove the WAR
COPY target/primefaces-extensions-showcase-*.war /tmp/primefaces-extensions-showcase.war
RUN unzip -q /tmp/primefaces-extensions-showcase.war -d /usr/local/tomee/webapps/ROOT && rm /tmp/primefaces-extensions-showcase.war

ENV CATALINA_OPTS="-Xms512m -Xmx1024m"

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3   CMD curl -f http://localhost:8080/health || exit 1

CMD ["catalina.sh", "run"]
