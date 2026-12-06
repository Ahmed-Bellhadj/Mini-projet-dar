package com.campusflow.messaging;

import com.campusflow.jndi.JndiServiceLocator;
import com.fasterxml.jackson.databind.ObjectMapper;
import javax.jms.Connection;
import javax.jms.DeliveryMode;
import javax.jms.JMSException;
import javax.jms.MessageProducer;
import javax.jms.Session;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Publishes events outside the TCP request thread, so broker outages never block CRUD operations. */
public final class EventPublisher implements AutoCloseable {
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> new Thread(r, "campus-jms-publisher"));
    private Connection connection;
    private Session session;
    private MessageProducer producer;

    public void publish(CampusEvent event) { worker.submit(() -> send(event)); }

    private synchronized void send(CampusEvent event) {
        try {
            if (connection == null) {
                connection = JndiServiceLocator.connectionFactory().createConnection();
                session = connection.createSession();
                producer = session.createProducer(JndiServiceLocator.campusEvents());
                producer.setDeliveryMode(DeliveryMode.NON_PERSISTENT);
                connection.start();
            }
            producer.send(session.createTextMessage(json.writeValueAsString(event)));
        } catch (Exception ex) {
            System.err.println("JMS publish unavailable; event was not delivered: " + ex.getMessage());
            closeConnection();
        }
    }

    private void closeConnection() { try { if (connection != null) connection.close(); } catch (JMSException ignored) { } finally { connection = null; session = null; producer = null; } }
    @Override public void close() { worker.shutdownNow(); closeConnection(); }
}
