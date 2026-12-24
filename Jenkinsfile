// CI: tests -> coverage -> Docker image -> registry.
// If a stage fails, the next ones do not run.
pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        timeout(time: 40, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    environment {
        JAVA_HOME = '/opt/java17'
        // Jenkins runs in a container: Testcontainers reaches MySQL through the host.
        TESTCONTAINERS_HOST_OVERRIDE = 'host.docker.internal'
    }

    stages {
        stage('Tests') {
            steps {
                // -Dtest is needed because Maven skips the *IT classes by default.
                sh 'sh ./mvnw -B clean verify "-Dtest=*Test,*Tests"'
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: true
                    script {
                        if (fileExists('target/site/jacoco/jacoco.xml')) {
                            recordCoverage(tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']])
                        }
                    }
                }
            }
        }

        stage('Build image') {
            steps {
                sh 'docker build --platform linux/amd64 -t "affiliatelink:ci-$(git rev-parse --short=7 HEAD)" .'
            }
        }

        stage('Push image') {
            environment {
                DOCKER_CONFIG = "${env.WORKSPACE_TMP}/docker"
            }
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub',
                        usernameVariable: 'HUB_USER', passwordVariable: 'HUB_TOKEN')]) {
                    sh '''
                        TAG=$(git rev-parse --short=7 HEAD)
                        IMAGE="$HUB_USER/affiliatelink"
                        mkdir -p "$DOCKER_CONFIG"
                        echo "$HUB_TOKEN" | docker login -u "$HUB_USER" --password-stdin
                        docker tag "affiliatelink:ci-$TAG" "$IMAGE:$TAG"
                        docker push "$IMAGE:$TAG"
                        if [ "$BRANCH_NAME" = "main" ]; then
                            docker tag "affiliatelink:ci-$TAG" "$IMAGE:latest"
                            docker push "$IMAGE:latest"
                        fi
                    '''
                }
            }
            post {
                always {
                    sh 'docker logout || true'
                }
            }
        }
    }
}