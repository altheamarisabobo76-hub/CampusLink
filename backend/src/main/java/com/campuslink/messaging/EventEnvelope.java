package com.campuslink.messaging;

import java.time.Instant;
import java.util.Map;

public record EventEnvelope(
        String eventType,
        String eventId,
        Instant timestamp,
        String source,
        Map<String, Object> data
) {
}
