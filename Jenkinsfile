// Every branch is built and tested. Only main can be deployed, and only after someone approves it.
pipeline {
    agent any

    options {
        disableConcurrentBuilds()
        timeout(time: 1, unit: 'HOURS')
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }

    environment {
        TAG = "${env.GIT_COMMIT.substring(0, 12)}"
        // The test site runs beside Jenkins, on the computer that owns the Docker engine.
        COMPOSE_PROJECT_NAME = "my-blog-ci-${env.BUILD_TAG.toLowerCase().replaceAll('[^a-z0-9]', '-')}"
        SITE_PORT = '18080'
        MAX_SUBMISSIONS = '1000'
        BASE_URL = 'http://host.docker.internal:18080'
        ADMIN_PASSWORD = 'pipeline-only-password'
        TESTCONTAINERS_HOST_OVERRIDE = 'host.docker.internal'
        CI = 'true'
    }

    stages {
        stage('Component tests') {
            parallel {
                stage('Services') {
                    steps {
                        sh 'mvn -B -ntp -f backend/pom.xml verify'
                    }
                }
                stage('Front end') {
                    steps {
                        dir('frontend') {
                            sh 'npm ci'
                            sh 'npm run lint'
                            sh 'npm test -- --reporter=default --reporter=junit --outputFile.junit=test-results/junit.xml'
                            sh 'npm run build'
                        }
                    }
                }
                stage('AWS plan') {
                    steps {
                        dir('infra/aws') {
                            sh 'tofu fmt -check -recursive'
                            sh 'tofu init -backend=false -input=false'
                            sh 'tofu test'
                        }
                    }
                }
            }
        }

        stage('Start test site') {
            steps {
                sh 'docker compose up --build --detach --wait'
            }
        }

        stage('Acceptance tests') {
            steps {
                sh 'mvn -B -ntp -f tests/acceptance/pom.xml test'
            }
        }

        stage('End-to-end tests') {
            steps {
                dir('tests/e2e') {
                    sh 'npm ci'
                    sh 'npx playwright test'
                }
            }
        }

        stage('Performance test') {
            steps {
                sh 'k6 run --quiet tests/performance/public-api.js'
                // Frees the port, because the next stage can wait a long time for an answer.
                sh 'docker compose down --volumes'
            }
        }

        stage('Deploy') {
            when {
                branch 'main'
                beforeInput true
            }
            input {
                message 'Put this version online?'
                ok 'Deploy'
            }
            environment {
                AWS_REGION = 'us-east-1'
            }
            steps {
                withCredentials([usernamePassword(
                        credentialsId: 'aws',
                        usernameVariable: 'AWS_ACCESS_KEY_ID',
                        passwordVariable: 'AWS_SECRET_ACCESS_KEY')]) {
                    sh 'scripts/push-images.sh "$TAG"'
                    sh 'scripts/deploy.sh "$TAG"'
                }
                sh 'scripts/check-live.sh'
            }
        }
    }

    post {
        always {
            junit testResults: '**/surefire-reports/TEST-*.xml, **/test-results/junit.xml', allowEmptyResults: true
            archiveArtifacts artifacts: 'tests/acceptance/target/acceptance-report.html, tests/e2e/playwright-report/**', allowEmptyArchive: true
            sh 'docker compose logs --no-color > compose.log 2>&1 || true'
            archiveArtifacts artifacts: 'compose.log', allowEmptyArchive: true
            sh 'docker compose down --volumes --remove-orphans'
        }
    }
}
