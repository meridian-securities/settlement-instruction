package com.meridian.settlement;

import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Request/reply CLIENT for position checks.
 * Sends a position check request to POS.CHECK.REQ and blocks waiting for the reply.
 * Uses JmsTemplate.sendAndReceive with a temporary reply queue.
 */
@Service
public class PositionCheckClient {

    private static final Logger log = LoggerFactory.getLogger(PositionCheckClient.class);

    @Autowired
    private JmsTemplate jmsTemplate;

    public String checkPosition(String requestJson) {
        log.info("Sending position check request: {}", requestJson);

        Message reply = jmsTemplate.sendAndReceive("POS.CHECK.REQ", session -> {
            TextMessage msg = session.createTextMessage(requestJson);
            msg.setJMSCorrelationID(UUID.randomUUID().toString());
            msg.setJMSReplyTo(session.createTemporaryQueue());
            return msg;
        });

        if (reply == null) {
            log.error("Position check timed out — no reply received");
            return null;
        }

        try {
            String responseText = ((TextMessage) reply).getText();
            log.info("Position check reply received: {}", responseText);
            return responseText;
        } catch (JMSException e) {
            log.error("Failed to read position check reply", e);
            return null;
        }
    }
}
