package com.meridian.settlement;

import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

/**
 * Consumes netted trade messages from the netting engine.
 * For each netted trade: checks position sufficiency, then generates a settlement instruction.
 */
@Component
public class NettedTradeListener {

    private static final Logger log = LoggerFactory.getLogger(NettedTradeListener.class);

    @Autowired
    private PositionCheckClient positionCheckClient;

    @Autowired
    private InstructionPublisher instructionPublisher;

    @JmsListener(destination = "TRADE.NETTED")
    public void handleNettedTrade(Message message) throws JMSException {
        if (!(message instanceof TextMessage textMessage)) {
            log.warn("Received non-text message on TRADE.NETTED, ignoring");
            return;
        }

        String body = textMessage.getText();
        String messageId = message.getJMSMessageID();

        log.info("Netted trade received: messageId={}, body={}", messageId, body);

        // Step 1: Check position via request/reply to position-manager
        String positionRequest = "{\"instrument\":\"" + extractField(body, "instrument") + "\","
                + "\"quantity\":" + extractIntField(body, "nettedQuantity") + "}";

        String positionResponse = positionCheckClient.checkPosition(positionRequest);
        log.info("Position check response: {}", positionResponse);

        boolean sufficient = positionResponse != null && positionResponse.contains("\"sufficient\":true");

        if (!sufficient) {
            log.warn("Insufficient position for trade messageId={}, publishing failed status", messageId);
            instructionPublisher.publishStatus(messageId, "FAILED", "Insufficient position");
            return;
        }

        // Step 2: Generate and publish settlement instruction
        String instruction = "{\"tradeId\":\"" + messageId + "\","
                + "\"instrument\":\"" + extractField(body, "instrument") + "\","
                + "\"side\":\"" + extractField(body, "side") + "\","
                + "\"quantity\":" + extractIntField(body, "nettedQuantity") + ","
                + "\"status\":\"PENDING\"}";

        instructionPublisher.publishInstruction(instruction);
        instructionPublisher.publishStatus(messageId, "INSTRUCTED", "Settlement instruction generated");

        log.info("Settlement instruction published for trade messageId={}", messageId);
    }

    private String extractField(String json, String field) {
        int idx = json.indexOf("\"" + field + "\"");
        if (idx == -1) return "";
        int start = json.indexOf("\"", idx + field.length() + 2) + 1;
        int end = json.indexOf("\"", start);
        return json.substring(start, end);
    }

    private int extractIntField(String json, String field) {
        int idx = json.indexOf("\"" + field + "\"");
        if (idx == -1) return 0;
        int start = json.indexOf(":", idx) + 1;
        int end = json.length();
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == ',' || c == '}') {
                end = i;
                break;
            }
        }
        return Integer.parseInt(json.substring(start, end).trim());
    }
}
