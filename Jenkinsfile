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
                        deleteDir()
                        unstash 'sources'
                        echo "JDK 17 | commit ${env.COMMIT_TESTE} | workspace ${env.WORKSPACE}"
                        sh 'java -version && mvn -version'
                        // Le suffixe distingue les rapports JUnit des deux JDK dans Jenkins.
                        sh 'mvn -B clean verify -Dsurefire.reportNameSuffix=jdk17'
                    }
                    post {
                        always {
                            junit 'target/surefire-reports/TEST-*.xml'
                        }
                        success {
                            // JDK 17 est la référence : la couverture du TP 2 est mesurée ici.
                            recordCoverage tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']],
                                           id: 'jacoco', name: 'Couverture JaCoCo',
                                           sourceDirectories: [[path: 'src/main/java']],
                                           // Seuils juste sous la couverture actuelle (lignes 43,08 %, branches 61,54 %) :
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
                        deleteDir()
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
    }
}
