# Digital Evidence Management System (DEMS)

A Spring Boot web application for securely uploading, managing, verifying (SHA-256), and auditing digital forensic evidence, paired with a multi-stage DevSecOps CI/CD pipeline (`Jenkinsfile`, SonarQube, OWASP Dependency-Check, Docker, Trivy, Kubernetes, and Slack).

## Features
- **Authentication & Role-Based Access**: `INVESTIGATOR` and `ADMIN` roles using Spring Security + BCrypt + CSRF protection.
- **Evidence Upload & Storage**: Upload documents, images, screenshots, logs, and archives with case numbers, categories, and acquisition notes.
- **SHA-256 Integrity Verification**: Computes SHA-256 on upload, verifies stored files on demand, and supports comparing external recovered copies against the original hash.
- **Immutable Access Tracking**: Logs every `UPLOAD`, `VIEW`, `DOWNLOAD`, `VERIFY_HASH`, `REPORT_EXPORT`, and `ARCHIVE` action with user, IP address, and timestamp.
- **PDF Custody Reports**: Generates downloadable Chain-of-Custody & Integrity PDF reports (`OpenPDF`).
- **Health Monitoring**: Exposes `/actuator/health/liveness` and `/actuator/health/readiness` for Kubernetes.

## Default Demo Accounts (when `DEMS_SEED_ENABLED=true`)
| Role | Username | Password |
| :--- | :--- | :--- |
| Administrator | `admin` | `Admin@1234` |
| Investigator | `investigator` | `Investigator@1234` |

## Running in VS Code or Eclipse
1. **Java Version**: This project targets **Java 17** (`pom.xml` uses `<java.version>17</java.version>`). If you have JDK 27 installed globally, configure **JDK 17 or JDK 21** for this project in Eclipse/VS Code (recommended for full JaCoCo/Spring Boot 3.4 compatibility).
2. **Start MySQL** (see [External Tools Setup Guide](docs/EXTERNAL_TOOLS_GUIDE.md)).
3. **Import Project**:
   - **Eclipse**: `File -> Import -> Maven -> Existing Maven Projects` -> select this folder -> Run `DemsApplication.java` as Spring Boot / Java Application.
   - **VS Code**: Open this folder with the *Extension Pack for Java* and *Spring Boot Extension Pack*, then run `DemsApplication.java`.
4. Open `http://localhost:8080/login.html`.

## External Software Setup
See [docs/EXTERNAL_TOOLS_GUIDE.md](docs/EXTERNAL_TOOLS_GUIDE.md) for step-by-step instructions on setting up **MySQL, Docker Desktop, GitHub, Jenkins, SonarQube, OWASP NVD key, Trivy, Kubernetes, and Slack**.
