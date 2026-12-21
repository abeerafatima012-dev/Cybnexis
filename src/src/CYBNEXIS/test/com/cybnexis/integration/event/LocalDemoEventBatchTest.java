package com.cybnexis.integration.event;

import com.cybnexis.integration.json.JsonObject;
import com.cybnexis.integration.json.JsonParser;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalDemoEventBatchTest {

    @Test
    void buildsOnlyLabeledReservedAddressFixturesForExistingDetectionRules() {
        JsonObject batch = JsonParser.parseObject(
                LocalDemoEventBatch.toJson(Instant.parse("2026-02-01T12:00:00Z")));
        List<Object> rawEvents = batch.getList("events");

        assertNotNull(rawEvents);
        assertEquals(24, rawEvents.size());

        List<JsonObject> events = rawEvents.stream()
                .map(LocalDemoEventBatchTest::asObject)
                .toList();
        assertEquals(6, countType(events, "FAILED_LOGIN"));
        assertEquals(16, countType(events, "NETWORK_FLOW"));
        assertEquals(1, countType(events, "SQL_INJECTION"));
        assertEquals(1, countType(events, "HTTP_FLOOD"));

        Set<String> eventIds = new HashSet<>();
        Set<String> deduplicationKeys = new HashSet<>();
        for (JsonObject event : events) {
            assertEquals("SIMULATION", event.getString("provenance"));
            assertTrue(event.getString("message").contains("SIMULATION"));
            assertFalse(event.getString("message").toLowerCase().contains("password="));
            assertTrue(isDocumentationAddress(event.getString("sourceAddress")));
            String destination = event.getString("destinationAddress");
            if (destination != null) {
                assertTrue(destination.startsWith("192.0.2."));
            }
            eventIds.add(event.getString("eventId"));
            deduplicationKeys.add(event.getString("deduplicationKey"));
        }
        assertEquals(events.size(), eventIds.size());
        assertEquals(events.size(), deduplicationKeys.size());
    }

    @Test
    void keepsDeduplicationKeysStableAcrossRepeatedGeneration() {
        Instant firstTime = Instant.parse("2026-02-01T12:00:00Z");
        Instant nextTime = firstTime.plusSeconds(60);
        List<String> firstKeys = eventKeys(LocalDemoEventBatch.toJson(firstTime));
        List<String> nextKeys = eventKeys(LocalDemoEventBatch.toJson(nextTime));

        assertEquals(firstKeys, nextKeys);
    }

    private static int countType(List<JsonObject> events, String type) {
        return (int) events.stream()
                .filter(event -> type.equals(event.getString("eventType")))
                .count();
    }

    private static List<String> eventKeys(String json) {
        List<Object> rawEvents = JsonParser.parseObject(json).getList("events");
        assertNotNull(rawEvents);
        return rawEvents.stream()
                .map(LocalDemoEventBatchTest::asObject)
                .map(event -> event.getString("deduplicationKey"))
                .toList();
    }

    private static JsonObject asObject(Object value) {
        return assertInstanceOf(JsonObject.class, value);
    }

    private static boolean isDocumentationAddress(String address) {
        return address != null
                && (address.startsWith("192.0.2.")
                || address.startsWith("198.51.100.")
                || address.startsWith("203.0.113."));
    }
}
