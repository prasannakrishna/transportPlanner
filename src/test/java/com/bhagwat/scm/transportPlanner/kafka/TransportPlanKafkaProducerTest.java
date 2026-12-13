package com.bhagwat.scm.transportPlanner.kafka;

import com.bhagwat.scm.kafka.producer.KafkaMessageProducer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.mockito.Mockito.*;

/** An event published inside a transaction is sent once it commits, and never if it rolls back; with no transaction it is sent at once. */
class TransportPlanKafkaProducerTest {
    private final KafkaMessageProducer kafka = mock(KafkaMessageProducer.class);
    private final TransportPlanKafkaProducer producer = new TransportPlanKafkaProducer(kafka);

    @AfterEach
    void clean() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    void withNoTransactionTheEventIsSentAtOnce() {
        producer.publishTransportOrderCreated("TO-1");
        verify(kafka).send("transport.order.created", (Object) "TO-1");
    }

    @Test
    void insideATransactionTheEventWaitsForTheCommit() {
        TransactionSynchronizationManager.initSynchronization();
        producer.publishTransportOrderCreated("TO-2");
        verifyNoInteractions(kafka);
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        verify(kafka).send("transport.order.created", (Object) "TO-2");
    }

    @Test
    void aTransactionThatRollsBackSendsNothing() {
        TransactionSynchronizationManager.initSynchronization();
        producer.publishTransportOrderCreated("TO-3");
        TransactionSynchronizationManager.getSynchronizations().forEach(sync -> sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
        verifyNoInteractions(kafka);
    }
}
