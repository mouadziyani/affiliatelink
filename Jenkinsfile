// CI : tests -> image Docker -> Docker Hub, à chaque push et sur chaque branche.
// Si une étape échoue, les suivantes ne s'exécutent pas.
pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        timeout(time: 40, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    environment {
        // profil test : valeurs factices, aucun secret ni base de données nécessaires
        SPRING_PROFILES_ACTIVE = 'test'
        IMAGE = 'moeuaed/affiliatelink'
    }

    stages {
        stage('Build et tests') {
            steps {
                sh 'chmod +x mvnw'
                sh './mvnw -B clean verify'
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: true
                    // rapport de couverture JaCoCo (HTML), téléchargeable depuis la page du build
                    archiveArtifacts artifacts: 'target/site/jacoco/**', allowEmptyArchive: true
                }
            }
        }

        stage('Image Docker') {
            steps {
                // tag = nom de la branche ("/" remplacé par "-") + numéro du build, ex : develop-12
                // Dockerfile.ci : reprend le JAR testé à l'étape précédente
                sh '''
                    TAG="$(echo "$BRANCH_NAME" | tr '/' '-')-$BUILD_NUMBER"
                    docker build -f Dockerfile.ci -t "$IMAGE:$TAG" .
                    echo "$TAG" > image-tag.txt
                '''
            }
        }

        stage('Publication Docker Hub') {
            steps {
                // le token vient des credentials Jenkins, jamais du repository
                withCredentials([usernamePassword(credentialsId: 'dockerhub',
                        usernameVariable: 'DOCKER_USER', passwordVariable: 'DOCKER_TOKEN')]) {
                    sh '''
                        TAG="$(cat image-tag.txt)"
                        echo "$DOCKER_TOKEN" | docker login -u "$DOCKER_USER" --password-stdin
                        docker push "$IMAGE:$TAG"
                        # latest = toujours la dernière version de main
                        if [ "$BRANCH_NAME" = "main" ]; then
                            docker tag "$IMAGE:$TAG" "$IMAGE:latest"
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