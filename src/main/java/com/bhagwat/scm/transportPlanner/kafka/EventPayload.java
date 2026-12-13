package com.bhagwat.scm.transportPlanner.kafka;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Reads an event as a map. The platform's shared Kafka configuration delivers every message to a listener as the raw JSON text (a String), so a listener that
 * declares a Map parameter is never invoked ("Cannot convert from String to Map") and its messages end up in the dead-letter topic. Listeners take the String and
 * call this. A message wrapped in a KafkaEventEnvelope ({"payload": {...}}) is unwrapped. Text that is not a JSON object gives null (logged), so a bad message is
 * skipped by the listener rather than failing it.
 */
final class EventPayload {
    private static final Logger log = LoggerFactory.getLogger(EventPayload.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private EventPayload() { }

    @SuppressWarnings("unchecked")
    static Map<String, Object> parse(String message) {
        if (message == null || message.isBlank()) return null;
        try {
            Map<String, Object> m = JSON.readValue(message, new TypeReference<Map<String, Object>>() { });
            return m.get("payload") instanceof Map<?, ?> p ? (Map<String, Object>) p : m;
        } catch (Exception e) {
            log.error("Event is not a JSON object, skipped: {}", e.getMessage());
            return null;
        }
    }
}
