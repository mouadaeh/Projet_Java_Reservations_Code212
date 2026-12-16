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
                    tools {
                        jdk 'jdk21'
                    }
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

        stage('Livraison (démo)') {
            steps {
                echo 'Quality Gate validée : livraison autorisée.'
            }
        }
    }
}
