// CI/CD : tests -> image Docker -> Docker Hub, à chaque push et sur chaque branche ;
// sur main seulement : déploiement de l'image publiée puis vérification de santé.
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

        stage('Déploiement') {
            // seule la branche main est déployée
            when { branch 'main' }
            steps {
                // les secrets de prod viennent du credential "Secret file" de Jenkins, jamais du repository
                withCredentials([file(credentialsId: 'affiliatelink-prod-env', variable: 'PROD_ENV')]) {
                    sh '''
                        export APP_TAG="$(cat image-tag.txt)"
                        docker compose -p affiliatelink-prod -f compose.prod.yaml --env-file "$PROD_ENV" pull app
                        docker compose -p affiliatelink-prod -f compose.prod.yaml --env-file "$PROD_ENV" up -d
                    '''
                }
                // la version déployée doit répondre (base de données comprise), sinon le pipeline échoue
                sh '''
                    for i in $(seq 1 30); do
                        if curl -fs http://affiliatelink-app:8080/actuator/health/readiness; then
                            echo ""
                            echo "Application déployée et prête"
                            exit 0
                        fi
                        sleep 5
                    done
                    echo "L'application ne répond pas après 2 min 30"
                    exit 1
                '''
            }
        }
    }
}