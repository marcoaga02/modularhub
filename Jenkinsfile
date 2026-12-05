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
        stage('Setup Environment') {
            steps {
                sh 'java -version'
                sh './mvnw -v'
                sh 'docker version'
            }
        }

        stage('Build and test') {
            steps {
                withCredentials([string(credentialsId: 'coveralls-repo-token', variable: 'COVERALLS_REPO_TOKEN')]) {
                    sh './mvnw -B -ntp clean verify -Pjacoco,coveralls'
                }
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

        stage('Backend Analysis') {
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

        stage('Frontend Analysis') {
            when { branch 'develop' }
            environment {
                SCANNER_HOME = tool 'sonar-scanner'
            }
            steps {
                dir('src/main/modularhub-ui') {
                    withSonarQubeEnv('sonarqube-homelab') {
                        sh '''"$SCANNER_HOME/bin/sonar-scanner" \\
                            -Dsonar.qualitygate.wait=true \\
                            -Dsonar.qualitygate.timeout=300'''
                    }
                }
            }
        }
    }
}