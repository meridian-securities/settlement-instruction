package com.meridian.settlement;

import jakarta.jms.ConnectionFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.config.DefaultJmsListenerContainerFactory;
import org.springframework.jms.core.JmsTemplate;

/**
 * JMS configuration for topic support.
 * Provides a topic-aware JmsTemplate and a topic listener container factory.
 */
@Configuration
public class JmsConfig {

    /**
     * JmsTemplate configured for pub/sub (topic) messaging.
     * Used by InstructionPublisher to publish to SETTLE.STATUS topic.
     */
    @Bean
    public JmsTemplate topicJmsTemplate(ConnectionFactory connectionFactory) {
        JmsTemplate template = new JmsTemplate(connectionFactory);
        template.setPubSubDomain(true);
        return template;
    }

    /**
     * Listener container factory for topic subscriptions.
     * Used by SsiSubscriber to receive durable topic messages.
     */
    @Bean
    public DefaultJmsListenerContainerFactory topicListenerFactory(ConnectionFactory connectionFactory) {
        DefaultJmsListenerContainerFactory factory = new DefaultJmsListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setPubSubDomain(true);
        factory.setSubscriptionDurable(true);
        factory.setClientId("settlement-instruction");
        return factory;
    }
}
