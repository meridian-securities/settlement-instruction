package com.meridian.settlement;

import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Subscribes to SSI (Standard Settlement Instructions) reference data updates.
 * Uses a durable topic subscription so updates are not missed during downtime.
 */
@Component
public class SsiSubscriber {

    private static final Logger log = LoggerFactory.getLogger(SsiSubscriber.class);

    private final Map<String, String> ssiCache = new ConcurrentHashMap<>();

    @JmsListener(
            destination = "REFDATA.SSI",
            subscription = "SETLINST_SSI_SUB",
            containerFactory = "topicListenerFactory"
    )
    public void handleSsiUpdate(Message message) throws JMSException {
        if (!(message instanceof TextMessage textMessage)) {
            log.warn("Received non-text message on REFDATA.SSI topic, ignoring");
            return;
        }

        String body = textMessage.getText();
        String messageId = message.getJMSMessageID();

        log.info("SSI reference data update received: messageId={}, body={}", messageId, body);

        // Cache the SSI data keyed by counterparty
        String counterparty = extractField(body, "counterparty");
        if (!counterparty.isEmpty()) {
            ssiCache.put(counterparty, body);
            log.info("SSI cache updated for counterparty={}, cacheSize={}", counterparty, ssiCache.size());
        }
    }

    public String getSsi(String counterparty) {
        return ssiCache.get(counterparty);
    }

    private String extractField(String json, String field) {
        int idx = json.indexOf("\"" + field + "\"");
        if (idx == -1) return "";
        int start = json.indexOf("\"", idx + field.length() + 2) + 1;
        int end = json.indexOf("\"", start);
        return json.substring(start, end);
    }
}
