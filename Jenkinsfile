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
                                   qualityGates: [
                                       [metric: 'LINE', threshold: 60.0, criticality: 'FAILURE']
                                   ]
                }
            }
        }
    }
}
