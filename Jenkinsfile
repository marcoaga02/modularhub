pipeline {
    agent { label 'jdk25 && docker' }

    tools {
        jdk 'jdk25'
    }

    options {
        timestamps()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '20'))
        timeout(time: 60, unit: 'MINUTES')
    }

    stages {
        stage('Environmen') {
            steps {
                sh 'java -version'
                sh './mvnw -v'
                sh 'docker version'
            }
        }

        stage('Build and test') {
            steps {
                sh './mvnw -B -ntp clean verify'
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/TEST-*.xml,target/failsafe-reports/TEST-*.xml',
                          allowEmptyResults: true
                    archiveArtifacts artifacts: 'target/site/jacoco/**,src/main/modularhub-ui/coverage/**',
                                     allowEmptyArchive: true
                }
            }
        }

        stage('SonarQube Analysis') {
            when { branch 'develop' }
            steps {
                withSonarQubeEnv('sonarqube-homelab') {
                    sh '''./mvnw -B -ntp \\
                        org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382:sonar \\
                        -Dsonar.qualitygate.wait=true \\
                        -Dsonar.qualitygate.timeout=300'''
                }
            }
        }
    }
}