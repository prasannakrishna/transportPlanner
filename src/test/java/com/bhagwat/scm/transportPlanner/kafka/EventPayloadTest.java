package com.bhagwat.scm.transportPlanner.kafka;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The shared Kafka configuration hands listeners the JSON text; EventPayload turns it into the map the planner's consumers read. */
class EventPayloadTest {
    @Test
    void theRtsCreatedMessageCarrierServiceSendsIsReadAsAMap() {
        Map<String, Object> e = EventPayload.parse("{\"trId\":\"t1\",\"rtsNumber\":\"RTS-1\",\"rtsId\":\"r1\",\"carrierId\":\"c1\",\"carrierName\":\"Sirsi Bengaluru Trunk Lines\",\"originCity\":\"Yellapur\"}");
        assertEquals("r1", e.get("rtsId"));
        assertEquals("c1", e.get("carrierId"));
    }

    @Test
    void anEnvelopeIsUnwrapped() {
        Map<String, Object> e = EventPayload.parse("{\"eventType\":\"X\",\"payload\":{\"rtsId\":\"r2\",\"carrierId\":\"c2\"}}");
        assertEquals("r2", e.get("rtsId"));
        assertNull(e.get("eventType"));
    }

    @Test
    void textThatIsNotAnObjectIsSkippedNotThrown() {
        assertNull(EventPayload.parse(null));
        assertNull(EventPayload.parse("  "));
        assertNull(EventPayload.parse("not json"));
        assertNull(EventPayload.parse("[1,2]"));
    }
}
