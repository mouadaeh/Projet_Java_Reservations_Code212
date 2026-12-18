pipeline {
    agent any
    tools {
            jdk 'jdk17'
        }
    options {
        skipDefaultCheckout()
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Vérification Maven') {
            steps {
                sh 'mvn -B clean verify'
            }
            post {
                always {
                    junit 'target/surefire-reports/TEST-*.xml'
                }
                success {
                    // Le rapport JaCoCo n'existe que si Maven atteint la phase verify (build réussi).
                    recordCoverage tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']],
                                   id: 'jacoco', name: 'Couverture JaCoCo',
                                   sourceDirectories: [[path: 'src/main/java']],
                                   // Seuils juste sous la couverture de référence (lignes 40 %, branches 60 %) :
                                   // ils bloquent toute baisse sans exiger de tester le serveur HTTP (Application).
                                   qualityGates: [
                                       [metric: 'LINE', threshold: 40.0, criticality: 'FAILURE'],
                                       [metric: 'BRANCH', threshold: 60.0, criticality: 'FAILURE']
                                   ]
                }
            }
        }

        stage('Analyse SonarQube') {
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh 'mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:4.0.0.4121:sonar -Dsonar.projectKey=reservations-code212'
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Archiver le JAR') {
            steps {
                archiveArtifacts artifacts: 'target/reservations-1.0.0.jar', fingerprint: true
                sh 'sha256sum target/reservations-1.0.0.jar'
                stash name: 'app-jar', includes: 'target/reservations-1.0.0.jar'
            }
        }

        stage('Approbation (main)') {
            when {
                beforeInput true
                branch 'main'
            }
            steps {
                timeout(time: 2, unit: 'MINUTES') {
                    input message: 'Promouvoir et démarrer le JAR validé ?', ok: 'Approuver'
                }
            }
        }

        stage('Promotion et vérification') {
            when {
                branch 'main'
            }
            steps {
                unstash 'app-jar'
                sh '''
                    sha256sum target/reservations-1.0.0.jar
                    java -jar target/reservations-1.0.0.jar 8090 > app.log 2>&1 &
                    APP_PID=$!
                    trap 'kill $APP_PID 2>/dev/null || true; wait $APP_PID 2>/dev/null || true' EXIT

                    for i in $(seq 1 15); do
                        CODE=$(curl -s -o /tmp/health.txt -w "%{http_code}" http://127.0.0.1:8090/health || echo "000")
                        BODY=$(cat /tmp/health.txt 2>/dev/null || true)
                        if [ "$CODE" = "200" ] && [ "$BODY" = "ok" ]; then
                            echo "Verification OK (tentative $i) : HTTP $CODE, body=$BODY"
                            exit 0
                        fi
                        sleep 1
                    done

                    echo "Echec verification /health (dernier code HTTP=$CODE)"
                    cat app.log || true
                    exit 1
                '''
            }
        }
    }
}
