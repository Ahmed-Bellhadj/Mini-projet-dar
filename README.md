# CampusFlow

CampusFlow is a Java 17 distributed campus incident coordination platform. It demonstrates three independent distributed responsibilities: TCP request/response operations, Artemis JMS publish/subscribe notifications, and JNDI lookup of JMS resources. H2 is central and only accessed by the server.

## Prerequisites

Install a JDK 17 and Maven 3.9+; run `java -version` and `mvn -version` to check. Network ports 5050 (server) and 61616 (Artemis) must be available. JavaFX native dependencies in this project target Windows.

## Start the demonstration

Open the root `pom.xml` in IntelliJ IDEA as a Maven project, set Project SDK to 17, and allow Maven to import dependencies. In three terminals at the project root:

```powershell
./scripts/start-broker.ps1
./scripts/start-server.ps1
./scripts/start-client.ps1
```

Start the client command again to demonstrate independent simultaneous users. The configuration is centralized in `src/main/resources/application.properties`; override an individual property with `-Dserver.host=...` (similarly for ports/database URL).

## Sample accounts

| Role | Username | Password |
|---|---|---|
| Student | `student` | `Campus123!` |
| Staff | `staff` | `Campus123!` |
| Administrator | `admin` | `Campus123!` |

## Main features

Student users report and follow incidents. Staff can claim, update and comment through protected TCP commands. Administrators can assign cases and manage users through protected API operations. All roles see real-time topic events. Incidents, comments and a change timeline are stored in H2. Priority suggestions are transparent rule-based logic in `CampusService`.

## Build and tests

```powershell
mvn clean test
mvn package
```

The included unit tests cover successful/failed login, authorization, creation, persistence, assignment, status updates and comments. For the manual integration test: start broker/server, launch student and staff clients, create an incident as student, observe `INCIDENT_CREATED` in staff’s feed, update as staff, then observe the resolution event in student’s feed and restart the server to verify persisted data.

## Troubleshooting

Start the broker before the server/clients. A `Live feed unavailable` message means Artemis is not reachable; core TCP functions remain independently testable. Remove only the project-local `data` folder to reset demo data. The application never deletes the database on normal startup.

See [architecture](docs/architecture.md) and [technology explanation](docs/technology-explanation.md) for diagrams and JNDI configuration details.
