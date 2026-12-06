# CampusFlow architecture

```mermaid
flowchart LR
 S[Student JavaFX client] -->|newline-delimited JSON / TCP| A[CampusFlow server]
 F[Staff JavaFX client] -->|TCP| A
 D[Admin JavaFX client] -->|TCP| A 
 A -->|JDBC| H[(H2 file database)]
 A -->|JNDI lookup + JMS publish| B[Artemis broker: CampusEvents Topic]
 B -->|JMS subscription| S
 B -->|JMS subscription| F
 B -->|JMS subscription| D
```

The server is the sole database client. A bounded worker pool accepts independent TCP sockets. Each request is JSON on one line and receives exactly one JSON response. Authentication creates an opaque server-side session token; every protected request is authorized by role on the server.

## Incident creation sequence

```mermaid
sequenceDiagram
 Client->>Server: CREATE_INCIDENT (TCP JSON)
 Server->>H2: transaction: insert incident + history
 Server->>JNDI: lookup ConnectionFactory / CampusEvents
 Server->>Broker: INCIDENT_CREATED (JMS Topic JSON)
 Broker-->>Clients: asynchronous event
 Server-->>Client: incident response
```
