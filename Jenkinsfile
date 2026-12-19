pipeline {
    // TP 5 : pas d'agent global. Chaque stage déclare le sien :
    // le checkout tourne sur l'agent, les tests dans une image Maven par JDK.
    agent none
    options {
        skipDefaultCheckout()
        timestamps()
    }

    stages {
        stage('Checkout') {
            agent any
            steps {
                script {
                    def scmVars = checkout scm
                    env.COMMIT_TESTE = scmVars.GIT_COMMIT
                }
                echo "Commit testé : ${env.COMMIT_TESTE}"
                // Une seule récupération du code : les deux JDK testent exactement les mêmes sources.
                stash name: 'sources'
            }
        }

        stage('Tests multi-JDK') {
            parallel {
                stage('JDK 17') {
                    agent {
                        docker {
                            image 'maven:3.9.9-eclipse-temurin-17'
                            // Cache Maven propre à ce JDK (volume Docker conservé entre les builds).
                            args '-v m2-jdk17:/root/.m2'
                        }
                    }
                    steps {
                        // Workspace distinct de la branche JDK 21 : on repart d'un dossier vide.
                        sh 'rm -rf src target'
                        unstash 'sources'
                        echo "JDK 17 | commit ${env.COMMIT_TESTE} | workspace ${env.WORKSPACE}"
                        sh 'java -version && mvn -version'
                        // Le suffixe distingue les rapports JUnit des deux JDK dans Jenkins.
                        sh 'mvn -B clean verify -Dsurefire.reportNameSuffix=jdk17'
                        // TP 6 : ce JAR testé est celui qui sera archivé puis promu. Son empreinte sert de référence.
                        script {
                            env.JAR_SHA256 = sh(
                                script: 'sha256sum target/reservations-1.0.0.jar | cut -d " " -f 1',
                                returnStdout: true
                            ).trim()
                        }
                        echo "SHA-256 du JAR testé : ${env.JAR_SHA256}"
                        stash name: 'app-jar', includes: 'target/reservations-1.0.0.jar'
                    }
                    post {
                        always {
                            junit 'target/surefire-reports/TEST-*.xml'
                        }
                        success {
                            // JDK 17 est la référence : la couverture du TP 2 est mesurée ici.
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

                stage('JDK 21') {
                    agent {
                        docker {
                            image 'maven:3.9.9-eclipse-temurin-21'
                            args '-v m2-jdk21:/root/.m2'
                        }
                    }
                    steps {
                        sh 'rm -rf src target'
                        unstash 'sources'
                        echo "JDK 21 | commit ${env.COMMIT_TESTE} | workspace ${env.WORKSPACE}"
                        sh 'java -version && mvn -version'
                        // Le pom.xml garde release 17 : le JDK 21 produit du bytecode Java 17.
                        sh 'mvn -B clean verify -Dsurefire.reportNameSuffix=jdk21'
                    }
                    post {
                        always {
                            junit 'target/surefire-reports/TEST-*.xml'
                        }
                    }
                }
            }
        }

        // TP 4 : analyse SonarQube sur l'agent Jenkins (même environnement que le TP 4,
        // qui joint le serveur SonarQube configuré dans Jenkins).
        stage('Analyse SonarQube') {
            agent any
            tools {
                jdk 'jdk21'
            }
            steps {
                deleteDir()
                unstash 'sources'
                withSonarQubeEnv('SonarQube') {
                    // verify recompile les classes et produit jacoco.xml, que SonarQube lit.
                    sh 'mvn -B clean verify org.sonarsource.scanner.maven:sonar-maven-plugin:4.0.0.4121:sonar -Dsonar.projectKey=reservations-code212'
                }
            }
        }

        // Sans agent : waitForQualityGate attend le webhook SonarQube sans occuper d'exécuteur.
        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        // TP 6 : le JAR vient du stage JDK 17, il n'est pas reconstruit.
        stage('Archiver le JAR') {
            agent any
            steps {
                deleteDir()
                unstash 'app-jar'
                // sha256sum -c échoue si le fichier ne correspond pas à l'empreinte de référence.
                sh 'echo "$JAR_SHA256  target/reservations-1.0.0.jar" | sha256sum -c -'
                archiveArtifacts artifacts: 'target/reservations-1.0.0.jar', fingerprint: true
            }
        }

        // Sans agent : l'attente de l'approbation n'occupe pas d'exécuteur.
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
            agent any
            tools {
                jdk 'jdk21'
            }
            when {
                beforeAgent true
                branch 'main'
            }
            steps {
                deleteDir()
                unstash 'app-jar'
                sh '''
                    echo "$JAR_SHA256  target/reservations-1.0.0.jar" | sha256sum -c -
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
