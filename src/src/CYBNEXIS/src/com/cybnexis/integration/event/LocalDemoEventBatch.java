package com.cybnexis.integration.event;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class LocalDemoEventBatch {

    private static final String PROVENANCE = "SIMULATION";
    private static final String DESTINATION_IP = "192.0.2.10";
    private static final String BRUTE_FORCE_IP = "198.51.100.42";
    private static final String PORT_PROBE_IP = "203.0.113.44";
    private static final String SQL_INJECTION_IP = "198.51.100.51";
    private static final String FLOOD_IP = "203.0.113.73";

    private LocalDemoEventBatch() {
    }

    public static String toJson(Instant now) {
        if (now == null) {
            throw new IllegalArgumentException("The demo event timestamp is required.");
        }

        List<DemoEvent> events = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            events.add(new DemoEvent(
                    "cybnexis-local-demo-v1-login-" + (i + 1),
                    "SYSLOG",
                    "FAILED_LOGIN",
                    BRUTE_FORCE_IP,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    now.minusSeconds(30L - i * 2L),
                    "SIMULATION fixture: failed-login sample " + (i + 1)
                            + " of 6; no credentials included.",
                    "cybnexis-local-demo-v1-login-" + (i + 1)));
        }

        for (int i = 0; i < 16; i++) {
            events.add(new DemoEvent(
                    "cybnexis-local-demo-v1-flow-" + (i + 1),
                    "NETWORK_FLOW",
                    "NETWORK_FLOW",
                    PORT_PROBE_IP,
                    DESTINATION_IP,
                    41000 + i,
                    2200 + i,
                    "TCP",
                    1L,
                    64L,
                    now.minusSeconds(20L - i),
                    "SIMULATION fixture: one synthetic TCP flow; no packet was sent.",
                    "cybnexis-local-demo-v1-flow-" + (i + 1)));
        }

        events.add(new DemoEvent(
                "cybnexis-local-demo-v1-sqli",
                "SYSLOG",
                "SQL_INJECTION",
                SQL_INJECTION_IP,
                null,
                null,
                null,
                null,
                null,
                null,
                now.minusSeconds(3),
                "SIMULATION fixture: explicit SQL-injection rule test; no payload.",
                "cybnexis-local-demo-v1-sqli"));
        events.add(new DemoEvent(
                "cybnexis-local-demo-v1-flood",
                "SYSLOG",
                "HTTP_FLOOD",
                FLOOD_IP,
                null,
                null,
                null,
                null,
                null,
                null,
                now.minusSeconds(1),
                "SIMULATION fixture: explicit traffic-flood rule test; no traffic sent.",
                "cybnexis-local-demo-v1-flood"));

        StringBuilder json = new StringBuilder("{\"events\":[");
        for (int i = 0; i < events.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            events.get(i).appendJson(json);
        }
        return json.append("]}").toString();
    }

    private record DemoEvent(
            String eventId,
            String sourceKind,
            String eventType,
            String sourceAddress,
            String destinationAddress,
            Integer sourcePort,
            Integer destinationPort,
            String protocol,
            Long packetCount,
            Long byteCount,
            Instant occurredAt,
            String message,
            String deduplicationKey) {

        private void appendJson(StringBuilder json) {
            json.append('{');
            boolean[] first = {true};
            appendString(json, first, "eventId", eventId);
            appendString(json, first, "sourceKind", sourceKind);
            appendString(json, first, "eventType", eventType);
            appendString(json, first, "sourceAddress", sourceAddress);
            appendString(json, first, "destinationAddress", destinationAddress);
            appendNumber(json, first, "sourcePort", sourcePort);
            appendNumber(json, first, "destinationPort", destinationPort);
            appendString(json, first, "protocol", protocol);
            appendNumber(json, first, "packetCount", packetCount);
            appendNumber(json, first, "byteCount", byteCount);
            appendString(json, first, "occurredAt", occurredAt.toString());
            appendString(json, first, "message", message);
            appendString(json, first, "provenance", PROVENANCE);
            appendString(json, first, "deduplicationKey", deduplicationKey);
            json.append('}');
        }
    }

    private static void appendString(StringBuilder json, boolean[] first,
                                     String name, String value) {
        if (value == null) {
            return;
        }
        appendName(json, first, name);
        appendQuoted(json, value);
    }

    private static void appendNumber(StringBuilder json, boolean[] first,
                                     String name, Number value) {
        if (value == null) {
            return;
        }
        appendName(json, first, name);
        json.append(value);
    }

    private static void appendName(StringBuilder json, boolean[] first,
                                   String name) {
        if (!first[0]) {
            json.append(',');
        }
        first[0] = false;
        appendQuoted(json, name);
        json.append(':');
    }

    private static void appendQuoted(StringBuilder json, String value) {
        json.append('"');
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\b' -> json.append("\\b");
                case '\f' -> json.append("\\f");
                case '\n' -> json.append("\\n");
                case '\r' -> json.append("\\r");
                case '\t' -> json.append("\\t");
                default -> {
                    if (character < 0x20) {
                        json.append(String.format("\\u%04x", (int) character));
                    } else {
                        json.append(character);
                    }
                }
            }
        }
        json.append('"');
    }
}
