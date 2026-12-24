// CI : tests et couverture à chaque push ; image Docker publiée seulement depuis main
pipeline {
    agent any

    options {
        timestamps()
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
                    junit 'target/surefire-reports/*.xml'
                    // rapport de couverture JaCoCo (HTML), téléchargeable depuis la page du build
                    archiveArtifacts artifacts: 'target/site/jacoco/**', allowEmptyArchive: true
                }
            }
        }

        stage('Image Docker') {
            when { branch 'main' }
            steps {
                sh "docker build -t ${IMAGE}:${BUILD_NUMBER} -t ${IMAGE}:latest ."
            }
        }

        stage('Publication Docker Hub') {
            when { branch 'main' }
            steps {
                // le token vient des credentials Jenkins, jamais du repository
                withCredentials([usernamePassword(credentialsId: 'dockerhub',
                        usernameVariable: 'DOCKER_USER', passwordVariable: 'DOCKER_TOKEN')]) {
                    sh 'echo "$DOCKER_TOKEN" | docker login -u "$DOCKER_USER" --password-stdin'
                    sh "docker push ${IMAGE}:${BUILD_NUMBER}"
                    sh "docker push ${IMAGE}:latest"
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