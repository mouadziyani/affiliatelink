# Jenkins LTS (Java 21) + le client Docker + les plugins utilisés par le Jenkinsfile
FROM jenkins/jenkins:lts-jdk21

USER root
# seulement le client Docker (pas le daemon), depuis l'image officielle
COPY --from=docker:cli /usr/local/bin/docker /usr/local/bin/docker
COPY --from=docker:cli /usr/local/libexec/docker/cli-plugins/docker-buildx /usr/local/libexec/docker/cli-plugins/docker-buildx
# docker compose : utilisé par le stage "Déploiement" (CD)
COPY --from=docker:cli /usr/local/libexec/docker/cli-plugins/docker-compose /usr/local/libexec/docker/cli-plugins/docker-compose

USER jenkins
# plugins installés au build de l'image : même Jenkins pour tout le monde
RUN jenkins-plugin-cli --plugins \
    credentials \
    credentials-binding \
    workflow-aggregator \
    workflow-multibranch \
    git \
    github-branch-source \
    junit \
    timestamper \
    pipeline-stage-view