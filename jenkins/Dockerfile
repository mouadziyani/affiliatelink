# Jenkins with what the pipeline needs: JDK 17, the Docker CLI and the plugins
FROM jenkins/jenkins:lts-jdk21
USER root
COPY --from=eclipse-temurin:17-jdk /opt/java/openjdk /opt/java17
COPY --from=docker:cli /usr/local/bin/docker /usr/local/bin/docker
COPY --from=docker:cli /usr/local/libexec/docker/cli-plugins/docker-buildx /usr/local/libexec/docker/cli-plugins/docker-buildx
RUN jenkins-plugin-cli --plugins workflow-aggregator pipeline-stage-view git junit coverage credentials-binding timestamper