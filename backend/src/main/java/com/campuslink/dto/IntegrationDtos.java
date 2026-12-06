package com.campuslink.dto;

import com.campuslink.entity.EventLog;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class IntegrationDtos {

    private IntegrationDtos() {
    }

    public record EventLogResponse(
            Long id,
            String eventId,
            String eventType,
            String routingKey,
            String status,
            String errorMessage,
            int retryCount,
            LocalDateTime createdAt,
            LocalDateTime consumedAt
    ) {
        public static EventLogResponse from(EventLog event) {
            return new EventLogResponse(
                    event.getId(),
                    event.getEventId(),
                    event.getEventType(),
                    event.getRoutingKey(),
                    event.getStatus().name(),
                    event.getErrorMessage(),
                    event.getRetryCount(),
                    event.getCreatedAt(),
                    event.getConsumedAt()
            );
        }
    }

    public record EventLogDetail(
            EventLogResponse event,
            String payload
    ) {
    }

    public record IntegrationStatus(
            boolean rabbitEnabled,
            boolean rabbitConnected,
            String rabbitHost,
            int rabbitPort,
            String exchange,
            String queueName,
            Map<String, Long> queueDepth,
            boolean databaseConnected,
            String databaseProduct,
            String databaseVersion,
            long totalEvents,
            long publishedEvents,
            long consumedEvents,
            long failedEvents,
            long fallbackEvents,
            List<EventLogResponse> recentEvents
    ) {
    }

    public record RetryResponse(
            String message,
            String status,
            String eventId
    ) {
    }

    public record SystemInfo(
            String application,
            String version,
            String javaVersion,
            String operatingSystem,
            String serverTime,
            String activeProfiles,
            String database,
            String rabbitMq
    ) {
    }
}
