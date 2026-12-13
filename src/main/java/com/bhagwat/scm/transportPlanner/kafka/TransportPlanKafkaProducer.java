package com.bhagwat.scm.transportPlanner.kafka;

import com.bhagwat.scm.kafka.producer.KafkaMessageProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component @RequiredArgsConstructor @Slf4j
public class TransportPlanKafkaProducer {
    private final KafkaMessageProducer kafkaMessageProducer;

    public void publishPlanCreated(String planId, Object payload) {
        send("transport.plan.created", planId, payload);
    }

    public void publishPlanUpdated(String planId, Object payload) {
        send("transport.plan.updated", planId, payload);
    }

    public void publishTransportOrderCreated(Object transportOrder) {
        send("transport.order.created", null, transportOrder);
    }

    /**
     * Sends the event, but only once the surrounding database transaction has committed. These events are published from inside transactional methods; sent straight
     * away, a transaction that rolled back afterwards had already told other services (a transport order that failed to save still made carrierService create its
     * shipment). With no transaction active the event is sent at once.
     */
    void send(String topic, String key, Object payload) {
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override public void afterCommit() { sendNow(topic, key, payload); }
                    });
            return;
        }
        sendNow(topic, key, payload);
    }

    void sendNow(String topic, String key, Object payload) {
        try {
            if (key == null) {
                kafkaMessageProducer.send(topic, payload);
            } else {
                kafkaMessageProducer.send(topic, key, payload);
            }
            log.info("Published to {} key={}", topic, key);
        } catch (Exception e) {
            log.error("Failed to publish to {}: {}", topic, e.getMessage());
        }
    }
}
