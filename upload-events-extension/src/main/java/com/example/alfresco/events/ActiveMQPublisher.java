package com.example.alfresco.events;

import jakarta.jms.Connection;
import jakarta.jms.DeliveryMode;
import jakarta.jms.Destination;
import jakarta.jms.MessageProducer;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;

import org.apache.activemq.ActiveMQConnectionFactory;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;

public class ActiveMQPublisher {

    private static final Log LOGGER =
            LogFactory.getLog(ActiveMQPublisher.class);

    private final String brokerUrl;
    private final String topicName;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public ActiveMQPublisher(String brokerUrl, String topicName) {
        this.brokerUrl = brokerUrl;
        this.topicName = topicName;
    }

    /**
     * Publish structured JSON payload to ActiveMQ topic
     */
    public void publish(String eventType, Map<String, Object> payload) {

        try {
            String jsonBody = objectMapper.writeValueAsString(payload);
            send(eventType, jsonBody);
        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to serialize payload for event " + eventType, e);
        }
    }

    private void send(String eventType, String body) {
        Connection connection = null;
        Session session = null;

        try {
            ActiveMQConnectionFactory factory =
                    new ActiveMQConnectionFactory(brokerUrl);

            connection = factory.createConnection();

            // ⭐ REQUIRED for durable topic publishers
            connection.setClientID("alfresco-repo-publisher");

            connection.start();

            session = connection.createSession(
                    false,
                    Session.AUTO_ACKNOWLEDGE
            );

            // 🔥 Topic destination
            Destination destination = session.createTopic(topicName);

            MessageProducer producer = session.createProducer(destination);

            // 🔒 Persistent delivery (broker restart safe)
            producer.setDeliveryMode(DeliveryMode.PERSISTENT);

            TextMessage message = session.createTextMessage(body);

            // 🧠 Useful message headers
            message.setStringProperty("eventType", eventType);
            message.setLongProperty("publishedAt", System.currentTimeMillis());

            producer.send(message);

            LOGGER.debug("📤 Published event [" + eventType + "] to topic " + topicName);

        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to publish message to ActiveMQ topic", e);
        } finally {
            try {
                if (session != null) session.close();
                if (connection != null) connection.close();
            } catch (Exception ignored) {}
        }
    }
}
