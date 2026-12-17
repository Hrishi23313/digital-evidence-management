
pipeline {
    agent any

    tools {
        // Use the exact Maven and JDK names configured in Jenkins
        maven 'Maven-3.9'
        jdk 'JDK-17'
    }

    environment {
        IMAGE_REPO = 'dems-app'
        IMAGE_TAG  = "${BUILD_NUMBER}"
        FULL_IMAGE = "${IMAGE_REPO}:${IMAGE_TAG}"
        K8S_NAMESPACE = 'dems'
        SLACK_CHANNEL = '#cicd-alerts'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                script {
                    env.GIT_SHORT_SHA = bat(
                        script: '@echo off\r\ngit rev-parse --short HEAD',
                        returnStdout: true
                    ).trim()
                }
            }
        }

        stage('Maven Build') {
            steps {
                bat 'mvn -B clean compile'
            }
        }

        stage('Automated JUnit Tests') {
            steps {
                bat 'mvn -B test'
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
                   bat "mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:5.1.0.4751:sonar -Dsonar.ws.timeout=180"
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
        withCredentials([string(credentialsId: 'NVD-API-KEY', variable: 'NVD_API_KEY')]) {
            bat 'mvn -B org.owasp:dependency-check-maven:check -DnvdApiKey=%NVD_API_KEY%'
        }
    }
    post {
        always {
            archiveArtifacts artifacts: 'target/dependency-check-report.*', allowEmptyArchive: true
        }
    }
}


       stage('Docker Build') {
    steps {
        bat """
            set "PATH=C:\\Users\\LENOVO\\AppData\\Local\\Programs\\DockerDesktop\\resources\\bin;%PATH%"
            where docker
            docker build -t ${FULL_IMAGE} -t ${IMAGE_REPO}:latest .
        """
    }
}

        stage('Trivy Container Image Scan') {
    environment {
        TRIVY_CACHE_DIR = 'D:\\TrivyCache'
    }
    steps {
        bat """
            trivy image --no-progress --timeout 10m --scanners vuln --format table -o target/trivy-report.txt ${FULL_IMAGE}
            trivy image --no-progress --timeout 10m --scanners vuln --exit-code 1 --severity CRITICAL,HIGH ${FULL_IMAGE}
        """
    }
    post {
        always {
            archiveArtifacts artifacts: 'target/trivy-report.txt',
                allowEmptyArchive: true
        }
    }
}

        stage('Push Image (Optional Registry)') {
            when {
                expression { return env.DOCKER_REGISTRY_CRED_ID?.trim() }
            }
            steps {
                withDockerRegistry(
                    url: 'https://index.docker.io/v1/',
                    credentialsId: env.DOCKER_REGISTRY_CRED_ID
                ) {
                    bat "docker push ${FULL_IMAGE}"
                }
            }
        }

        stage('Deploy to Kubernetes') {
            steps {
                bat """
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
                channel: "#all-hk",
                color: 'good',
                message: "DEMS Pipeline PASSED | Build #${BUILD_NUMBER} (${env.GIT_SHORT_SHA ?: 'unknown'}) | Deployed ${FULL_IMAGE} to Kubernetes ${K8S_NAMESPACE} | ${BUILD_URL}"
            )
        }

        failure {
            slackSend(
                channel: "#all-hk",
                color: 'danger',
                message: "DEMS Pipeline FAILED | Build #${BUILD_NUMBER} (${env.GIT_SHORT_SHA ?: 'unknown'}) | Check logs: ${BUILD_URL}"
            )
        }
    }
}
