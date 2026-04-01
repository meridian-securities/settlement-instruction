package com.meridian.settlement;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Service;

/**
 * Publishes settlement instructions to the SETTLE.INSTR queue
 * and settlement status updates to the SETTLE.STATUS topic.
 */
@Service
public class InstructionPublisher {

    private static final Logger log = LoggerFactory.getLogger(InstructionPublisher.class);

    @Autowired
    private JmsTemplate jmsTemplate;

    @Autowired
    @Qualifier("topicJmsTemplate")
    private JmsTemplate topicJmsTemplate;

    /**
     * Publishes a settlement instruction to the SETTLE.INSTR queue.
     */
    public void publishInstruction(String instructionJson) {
        log.info("Publishing settlement instruction to SETTLE.INSTR: {}", instructionJson);
        jmsTemplate.convertAndSend("SETTLE.INSTR", instructionJson);
    }

    /**
     * Publishes a settlement status update to the SETTLE.STATUS topic.
     */
    public void publishStatus(String tradeId, String status, String detail) {
        String statusJson = "{\"tradeId\":\"" + tradeId + "\","
                + "\"status\":\"" + status + "\","
                + "\"detail\":\"" + detail + "\","
                + "\"timestamp\":" + System.currentTimeMillis() + "}";

        log.info("Publishing settlement status to SETTLE.STATUS topic: {}", statusJson);
        topicJmsTemplate.convertAndSend("SETTLE.STATUS", statusJson);
    }
}
