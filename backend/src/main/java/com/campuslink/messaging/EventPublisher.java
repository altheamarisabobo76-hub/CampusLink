package com.campuslink.messaging;

import com.campuslink.entity.EventLog;
import com.campuslink.repository.EventLogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

    private final EventLogRepository eventLogRepository;
    private final EventProcessor eventProcessor;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<RabbitTemplate> rabbitTemplateProvider;

    @Value("${app.rabbitmq.enabled:true}")
    private boolean rabbitEnabled;

    @Value("${app.rabbitmq.exchange:campuslink.events}")
    private String exchange;

    @Value("${app.rabbitmq.source:campuslink-api}")
    private String source;

    public EventPublisher(EventLogRepository eventLogRepository,
                          EventProcessor eventProcessor,
                          ObjectMapper objectMapper,
                          ObjectProvider<RabbitTemplate> rabbitTemplateProvider) {
        this.eventLogRepository = eventLogRepository;
        this.eventProcessor = eventProcessor;
        this.objectMapper = objectMapper;
        this.rabbitTemplateProvider = rabbitTemplateProvider;
    }

    public void publish(String eventType, Map<String, Object> data) {
        String eventId = "evt-" + eventType.replace('.', '-') + "-" + UUID.randomUUID();
        EventEnvelope envelope = new EventEnvelope(eventType, eventId, Instant.now(), source, data);
        String payload;
        try {
            payload = objectMapper.writeValueAsString(envelope);
        } catch (Exception ex) {
            log.error("Unable to serialize event {}", eventType, ex);
            return;
        }

        EventLog eventLog = new EventLog();
        eventLog.setEventId(eventId);
        eventLog.setEventType(eventType);
        eventLog.setRoutingKey(eventType);
        eventLog.setPayload(payload);
        eventLog.setStatus(EventLog.Status.PUBLISHED);
        eventLogRepository.save(eventLog);

        if (!rabbitEnabled) {
            applyFallback(envelope, eventLog, "RabbitMQ integration is disabled by configuration.");
            return;
        }

        RabbitTemplate rabbitTemplate = rabbitTemplateProvider.getIfAvailable();
        if (rabbitTemplate == null) {
            applyFallback(envelope, eventLog, "RabbitTemplate bean is not available.");
            return;
        }

        try {
            rabbitTemplate.convertAndSend(exchange, eventType, envelope);
            log.info("Published event {} with routing key {}", eventId, eventType);
        } catch (Exception ex) {
            log.warn("RabbitMQ publish failed for {}. Applying local notification fallback. Reason: {}",
                    eventType, ex.getMessage());
            eventLog.setErrorMessage(truncate(ex.getMessage()));
            applyFallback(envelope, eventLog,
                    "RabbitMQ unavailable: " + ex.getMessage());
        }
    }

    public String publishAndReturnId(String eventType, Map<String, Object> data) {
        publish(eventType, data);
        return eventType;
    }

    private void applyFallback(EventEnvelope envelope, EventLog eventLog, String error) {
        eventLog.setErrorMessage(truncate(error));
        try {
            eventProcessor.process(envelope);
            eventLog.setStatus(EventLog.Status.FALLBACK_PROCESSED);
            eventLog.setConsumedAt(java.time.LocalDateTime.now());
        } catch (Exception ex) {
            eventLog.setStatus(EventLog.Status.FAILED);
            eventLog.setErrorMessage(truncate(error + " | Local fallback failed: " + ex.getMessage()));
            log.error("Local event fallback failed for {}", envelope.eventType(), ex);
        }
        eventLogRepository.save(eventLog);
    }

    private String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() > 490 ? value.substring(0, 490) : value;
    }
}
