// CI/CD : tests -> image Docker -> Docker Hub, à chaque push et sur chaque branche ;
// sur main seulement : déploiement du JAR testé sur le serveur (SSH) puis vérification de santé.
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
            // seule la branche main est déployée : le JAR testé remplace celui du serveur
            when { branch 'main' }
            steps {
                // clé SSH et adresse du serveur viennent des credentials Jenkins ;
                // les secrets de l'application restent dans le .env du serveur
                withCredentials([
                        sshUserPrivateKey(credentialsId: 'vps-ssh', keyFileVariable: 'SSH_KEY', usernameVariable: 'SSH_USER'),
                        string(credentialsId: 'vps-host', variable: 'VPS_HOST')]) {
                    sh '''
                        SSH_OPTS="-i $SSH_KEY -o StrictHostKeyChecking=accept-new"
                        JAR="$(ls target/*.jar | head -n 1)"

                        # copie sous un nom temporaire : l'ancienne version tourne encore
                        scp $SSH_OPTS "$JAR" "$SSH_USER@$VPS_HOST:affiliatelink/app-new.jar"

                        # bascule : l'ancien JAR est gardé pour un retour arrière,
                        # seul le conteneur de l'application est recréé (la base reste en place)
                        ssh $SSH_OPTS "$SSH_USER@$VPS_HOST" '
                            set -e
                            cd ~/affiliatelink
                            cp app.jar app-previous.jar
                            mv app-new.jar app.jar
                            docker compose up -d --no-deps --force-recreate app
                        '

                        # la nouvelle version doit répondre (base de données comprise), sinon le pipeline échoue
                        ssh $SSH_OPTS "$SSH_USER@$VPS_HOST" '
                            for i in $(seq 1 30); do
                                if curl -fs http://127.0.0.1:8106/actuator/health/readiness; then
                                    echo ""
                                    echo "Application déployée et prête"
                                    exit 0
                                fi
                                sleep 5
                            done
                            echo "L application ne répond pas après 2 min 30"
                            docker logs --tail 50 affiliatelink-app
                            exit 1
                        '
                    '''
                }
            }
        }
    }
}