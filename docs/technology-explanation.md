# Distributed technologies

* **TCP sockets** are implemented by `ServerApplication`, `ClientHandler` and `ClientConnection`. They carry login and all synchronous commands. The protocol is newline-delimited JSON, avoiding Java serialization. The JavaFX client performs calls in an executor.
* **JMS** is implemented by `EventPublisher` and `EventSubscriber`. The independent `BrokerApplication` starts Apache ActiveMQ Artemis and exposes Topic `CampusEvents`. The server emits structured JSON events after committed business actions; each connected client uses a topic consumer for its live feed.
* **JNDI** is not documentary only: `JndiServiceLocator` invokes `InitialContext.lookup("ConnectionFactory")` and `lookup("CampusEvents")`. `src/main/resources/jndi.properties` registers the Artemis TCP connection factory and topic centrally.

Because topic events are intentionally non-durable real-time notifications, a reconnecting client reloads its source of truth through TCP from H2. Event IDs are deduplicated during a subscriber’s process lifetime.
