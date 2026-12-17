pipeline {
    agent any

    tools {
        maven 'Maven-3.9'
        jdk 'JDK-17'
    }

    environment {
        // Replace with your Docker Hub username or private registry (e.g., docker.io/myuser/dems-app)
        IMAGE_REPO = 'dems-app'
        IMAGE_TAG  = "${BUILD_NUMBER}"
        FULL_IMAGE = "${IMAGE_REPO}:${IMAGE_TAG}"
        K8S_NAMESPACE = 'dems'
        SLACK_CHANNEL = '#cicd-alerts'
        // Optional Jenkins credential IDs:
        // NVD_API_KEY = credentials('nvd-api-key')
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                script {
                    env.GIT_SHORT_SHA = sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()
                }
            }
        }

        stage('Maven Build') {
            steps {
                sh 'mvn -B clean compile'
            }
        }

        stage('Automated JUnit Tests') {
            steps {
                sh 'mvn -B test'
            }
            post {
                always {
                    junit 'target/surefire-reports/*.xml'
                }
            }
        }

        stage('SonarQube Code Quality & SAST') {
            steps {
                withSonarQubeEnv('SonarQube-Server') {
                    sh 'mvn -B sonar:sonar'
                }
            }
        }

        stage('SonarQube Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('OWASP Dependency-Check') {
            steps {
                sh 'mvn -B org.owasp:dependency-check-maven:check'
            }
            post {
                always {
                    archiveArtifacts artifacts: 'target/dependency-check-report.*', allowEmptyArchive: true
                }
            }
        }

        stage('Docker Build') {
            steps {
                sh "docker build -t ${FULL_IMAGE} -t ${IMAGE_REPO}:latest ."
            }
        }

        stage('Trivy Container Image Scan') {
            steps {
                sh """
                    trivy image --no-progress --format table -o target/trivy-report.txt ${FULL_IMAGE}
                    trivy image --no-progress --exit-code 1 --severity CRITICAL,HIGH ${FULL_IMAGE}
                """
            }
            post {
                always {
                    archiveArtifacts artifacts: 'target/trivy-report.txt', allowEmptyArchive: true
                }
            }
        }

        stage('Push Image (Optional Registry)') {
            when {
                expression { return env.DOCKER_REGISTRY_CRED_ID?.trim() }
            }
            steps {
                withDockerRegistry(  url: 'https://index.docker.io/v1/',credentialsId: env.DOCKER_REGISTRY_CRED_ID) {
                    sh "docker push ${FULL_IMAGE}"
                }
            }
        }

        stage('Deploy to Kubernetes') {
            steps {
                sh """
                    kubectl apply -f k8s/namespace.yaml
                    kubectl apply -f k8s/configmap.yaml
                    kubectl apply -f k8s/secrets.yaml
                    kubectl apply -f k8s/mysql-pvc.yaml
                    kubectl apply -f k8s/mysql-deployment.yaml
                    kubectl apply -f k8s/evidence-pvc.yaml
                    kubectl apply -f k8s/app-deployment.yaml
                    kubectl apply -f k8s/app-service.yaml
                    kubectl set image deployment/dems-app dems-app=${FULL_IMAGE} -n ${K8S_NAMESPACE}
                    kubectl rollout status deployment/dems-app -n ${K8S_NAMESPACE} --timeout=180s
                """
            }
        }
    }

    post {
        success {
            slackSend(
                channel: "${SLACK_CHANNEL}",
                color: 'good',
                message: "✅ *DEMS Pipeline PASSED* | Build #${BUILD_NUMBER} (${GIT_SHORT_SHA}) | Deployed `${FULL_IMAGE}` to Kubernetes `${K8S_NAMESPACE}` | ${BUILD_URL}"
            )
        }
        failure {
            slackSend(
                channel: "${SLACK_CHANNEL}",
                color: 'danger',
                message: "❌ *DEMS Pipeline FAILED* | Build #${BUILD_NUMBER} (${GIT_SHORT_SHA}) | Check logs: ${BUILD_URL}"
            )
        }
    }
}
