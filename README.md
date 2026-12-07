# Infrastructure Health Monitor

A small Java 21 HTTP service used to practice a Windows Jenkins CI/CD deployment.

## Endpoints

- `GET /health` - returns the service health as JSON.
- `GET /api/status` - returns service name, running status, and version.
- `GET /` - returns a short welcome response.

Default port: `8082` (can be overridden with `-Dserver.port=PORT`).

## Build and test locally

```cmd
mvn clean verify
```

## Run locally

```cmd
java -Dserver.port=8082 -jar target\infrastructure-health-monitor-1.0.0.jar
```

Then open `http://localhost:8082/health`.

## Jenkins deployment

The Jenkinsfile assumes Windows Jenkins, Java 21 available to the Jenkins service account, and Maven at `C:\tools\apache-maven\apache-maven-3.10.2\bin\mvn.cmd`. It deploys the application to `C:\DevOps\deploy-health-monitor` on port `8082`.
