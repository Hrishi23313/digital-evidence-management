# External Software Setup Guide (Outside VS Code / Eclipse)

This guide lists every external tool required to run the database, containers, and full DevSecOps CI/CD pipeline, along with the exact steps to configure each one.

---

## 1. JDK 17 (Recommended if your global JDK is 27)
- Install **Eclipse Temurin JDK 17 (LTS)** or **JDK 21 (LTS)** and select it as the project JRE in VS Code / Eclipse.
- Reason: Spring Boot 3.4 + JaCoCo 0.8.12 + Mockito are guaranteed to run cleanly on JDK 17/21 without bytecode-version issues.

## 2. Docker Desktop (Windows)
1. Start **Docker Desktop** and wait until the engine status shows **Running**.
2. Enable **Kubernetes** inside Docker Desktop (`Settings -> Kubernetes -> Enable Kubernetes -> Apply & Restart`), OR install **Minikube** if you prefer Minikube.

## 3. MySQL Database
**Option A (Fastest — via Docker):**
```powershell
docker compose up -d mysql
```
This automatically creates the `dems` database, user `dems_user`, and password `dems_password` matching `src/main/resources/application.yml`.

**Option B (Standalone MySQL Server / Workbench):**
Run these SQL commands in MySQL:
```sql
CREATE DATABASE IF NOT EXISTS dems;
CREATE USER IF NOT EXISTS 'dems_user'@'localhost' IDENTIFIED BY 'dems_password';
GRANT ALL PRIVILEGES ON dems.* TO 'dems_user'@'localhost';
FLUSH PRIVILEGES;
```

## 4. Run Full App Locally in Docker (Optional Check)
```powershell
docker compose up --build
```
Then visit `http://localhost:8080/login.html`.

## 5. GitHub
1. Create a new repository on GitHub (e.g., `digital-evidence-management`).
2. Initialize and push this project:
   ```powershell
   git init
   git add .
   git commit -m "Initial DEMS app and CI/CD pipeline"
   git branch -M main
   git remote add origin https://github.com/<your-username>/digital-evidence-management.git
   git push -u origin main
   ```
3. (If Jenkins is reachable from GitHub via public URL/ngrok) Add a GitHub Webhook (`Repo Settings -> Webhooks -> Add webhook`) pointing to `<JENKINS_URL>/github-webhook/`. Otherwise, use "Poll SCM" (`H/5 * * * *`) in Jenkins.

## 6. SonarQube (Code Quality & SAST)
1. Start SonarQube via Docker:
   ```powershell
   docker run -d --name sonarqube -p 9000:9000 sonarqube:lts-community
   ```
2. Open `http://localhost:9000` (default login: `admin` / `admin`, change password on first login).
3. Go to **My Account -> Security -> Generate Token** (type: Global Analysis Token). Save this token.
4. Go to **Administration -> Configuration -> Webhooks -> Create** and add:
   - URL: `http://<JENKINS_HOST>:8080/sonarqube-webhook/`

## 7. OWASP Dependency-Check (Optional NVD API Key)
- OWASP Dependency-Check works without a key (slower) or much faster with a free NVD API Key from `https://nvd.nist.gov/developers/request-an-api-key`.
- If you get a key, store it in Jenkins Credentials as Secret Text (`nvd-api-key`) and uncomment `NVD_API_KEY = credentials('nvd-api-key')` in `Jenkinsfile`.

## 8. Trivy (Docker Image Scanner)
Install Trivy on the machine/container where Jenkins runs:
- **Windows (winget):** `winget install AquaSecurity.Trivy`
- **Ubuntu/Debian Jenkins agent:**
  ```bash
  sudo apt-get install wget apt-transport-https gnupg lsb-release
  wget -qO - https://aquasecurity.github.io/trivy-repo/deb/public.key | sudo apt-key add -
  echo deb https://aquasecurity.github.io/trivy-repo/deb $(lsb_release -sc) main | sudo tee -a /etc/apt/sources.list.d/trivy.list
  sudo apt-get update && sudo apt-get install trivy
  ```

## 9. Slack Notifications
1. In your Slack workspace, create a channel named `#cicd-alerts`.
2. Install the **Jenkins CI** app in Slack (`https://slack.com/apps`) -> choose `#cicd-alerts` -> copy the **Team Subdomain** and **Integration Token**.

## 10. Jenkins Setup
1. Run Jenkins (LTS) with Docker socket + `kubectl` + `trivy` access (or install Jenkins directly on your host/VM):
   - Install Plugins (**Manage Jenkins -> Plugins**):
     - `Pipeline`
     - `Git` / `GitHub`
     - `SonarQube Scanner`
     - `Slack Notification`
     - `Docker Pipeline`
2. Configure Tools (**Manage Jenkins -> Tools**):
   - **JDK**: Name = `JDK-17`, point to JDK 17 installation.
   - **Maven**: Name = `Maven-3.9`, install automatically or point to Maven 3.9+.
3. Configure System (**Manage Jenkins -> System**):
   - **SonarQube servers**: Name = `SonarQube-Server`, Server URL = `http://<SONAR_HOST>:9000`, add the SonarQube token credential.
   - **Slack**: Enter Workspace (Team Subdomain), Credential (Secret text with Slack token), Default channel = `#cicd-alerts`.
4. Create Pipeline Job:
   - **New Item -> Pipeline** -> Name: `dems-secure-pipeline`.
   - Under **Pipeline**: Definition = `Pipeline script from SCM`, SCM = `Git`, Repository URL = your GitHub URL, Script Path = `Jenkinsfile`.
   - Click **Build Now**.

## 11. Kubernetes Verification
Once Jenkins deploys (or if you apply manifests manually):
```powershell
docker build -t dems-app:latest .
kubectl apply -f k8s/
kubectl get pods -n dems
```
Access the deployed application at: `http://localhost:30080/login.html` (Docker Desktop K8s) or `minikube service dems-app-service -n dems`.
