package com.campuslink.service;

import com.campuslink.dto.IntegrationDtos;
import com.campuslink.entity.EventLog;
import com.campuslink.messaging.EventEnvelope;
import com.campuslink.messaging.EventLogService;
import com.campuslink.messaging.EventProcessor;
import com.campuslink.messaging.RabbitMQConfig;
import com.campuslink.repository.EventLogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.QueueInformation;
import org.springframework.amqp.rabbit.connection.Connection;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.DatabaseMetaData;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class IntegrationService {

    private final EventLogRepository eventLogRepository;
    private final EventLogService eventLogService;
    private final EventProcessor eventProcessor;
    private final DataSource dataSource;
    private final ObjectProvider<ConnectionFactory> connectionFactoryProvider;
    private final ObjectProvider<RabbitAdmin> rabbitAdminProvider;
    private final ObjectProvider<RabbitTemplate> rabbitTemplateProvider;
    private final ObjectMapper objectMapper;

    @Value("${app.rabbitmq.enabled:true}")
    private boolean rabbitEnabled;

    @Value("${app.rabbitmq.host:localhost}")
    private String rabbitHost;

    @Value("${app.rabbitmq.port:5672}")
    private int rabbitPort;

    @Value("${app.rabbitmq.exchange:campuslink.events}")
    private String exchange;

    public IntegrationService(EventLogRepository eventLogRepository,
                              EventLogService eventLogService,
                              EventProcessor eventProcessor,
                              DataSource dataSource,
                              ObjectProvider<ConnectionFactory> connectionFactoryProvider,
                              ObjectProvider<RabbitAdmin> rabbitAdminProvider,
                              ObjectProvider<RabbitTemplate> rabbitTemplateProvider,
                              ObjectMapper objectMapper) {
        this.eventLogRepository = eventLogRepository;
        this.eventLogService = eventLogService;
        this.eventProcessor = eventProcessor;
        this.dataSource = dataSource;
        this.connectionFactoryProvider = connectionFactoryProvider;
        this.rabbitAdminProvider = rabbitAdminProvider;
        this.rabbitTemplateProvider = rabbitTemplateProvider;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public IntegrationDtos.IntegrationStatus status() {
        DatabaseInfo database = databaseInfo();
        boolean rabbitConnected = rabbitEnabled && checkRabbitConnection();
        Map<String, Long> queueDepth = new LinkedHashMap<>();
        if (rabbitConnected) {
            queueDepth.put("notificationQueue", queueDepth(RabbitMQConfig.NOTIFICATION_QUEUE));
            queueDepth.put("deadLetterQueue", queueDepth(RabbitMQConfig.DEAD_LETTER_QUEUE));
        }

        return new IntegrationDtos.IntegrationStatus(
                rabbitEnabled,
                rabbitConnected,
                rabbitHost,
                rabbitPort,
                exchange,
                RabbitMQConfig.NOTIFICATION_QUEUE,
                queueDepth,
                database.connected(),
                database.product(),
                database.version(),
                eventLogRepository.count(),
                eventLogRepository.countByStatus(EventLog.Status.PUBLISHED),
                eventLogRepository.countByStatus(EventLog.Status.CONSUMED),
                eventLogRepository.countByStatus(EventLog.Status.FAILED),
                eventLogRepository.countByStatus(EventLog.Status.FALLBACK_PROCESSED),
                eventLogRepository.findTop100ByOrderByCreatedAtDesc().stream().limit(12)
                        .map(IntegrationDtos.EventLogResponse::from).toList()
        );
    }

    @Transactional(readOnly = true)
    public List<IntegrationDtos.EventLogResponse> events(String q, String status, int limit) {
        EventLog.Status statusValue = null;
        if (status != null && !status.isBlank()) {
            try {
                statusValue = EventLog.Status.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new com.campuslink.exception.BadRequestException("Invalid event status filter.");
            }
        }
        return eventLogRepository.search(blankToNull(q), statusValue,
                        PageRequest.of(0, Math.min(Math.max(limit, 1), 300)))
                .stream().map(IntegrationDtos.EventLogResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public IntegrationDtos.EventLogDetail eventDetail(Long id) {
        EventLog event = eventLogRepository.findById(id)
                .orElseThrow(() -> new com.campuslink.exception.ResourceNotFoundException("Event log not found."));
        return new IntegrationDtos.EventLogDetail(IntegrationDtos.EventLogResponse.from(event), event.getPayload());
    }

    @Transactional
    public IntegrationDtos.RetryResponse retry(Long id) {
        EventLog event = eventLogRepository.findById(id)
                .orElseThrow(() -> new com.campuslink.exception.ResourceNotFoundException("Event log not found."));
        if (event.getStatus() == EventLog.Status.CONSUMED) {
            return new IntegrationDtos.RetryResponse("This event was already consumed.", "CONSUMED",
                    event.getEventId());
        }
        if (event.getPayload() == null || event.getPayload().isBlank()) {
            throw new com.campuslink.exception.BadRequestException("The event payload is empty and cannot be retried.");
        }

        EventEnvelope envelope;
        try {
            envelope = objectMapper.readValue(event.getPayload(), EventEnvelope.class);
        } catch (Exception ex) {
            throw new com.campuslink.exception.BadRequestException("The stored event payload is not valid JSON.");
        }

        event.setRetryCount(event.getRetryCount() + 1);
        event.setStatus(EventLog.Status.PUBLISHED);
        event.setErrorMessage(null);
        eventLogRepository.save(event);

        if (rabbitEnabled) {
            RabbitTemplate rabbitTemplate = rabbitTemplateProvider.getIfAvailable();
            if (rabbitTemplate != null) {
                try {
                    rabbitTemplate.convertAndSend(exchange, event.getEventType(), envelope);
                    return new IntegrationDtos.RetryResponse("Event re-published to RabbitMQ.",
                            "PUBLISHED", event.getEventId());
                } catch (Exception ex) {
                    event.setErrorMessage(truncate("RabbitMQ unavailable: " + ex.getMessage()));
                }
            }
        }

        try {
            eventProcessor.process(envelope);
            event.setStatus(EventLog.Status.FALLBACK_PROCESSED);
            event.setConsumedAt(LocalDateTime.now());
            eventLogRepository.save(event);
            return new IntegrationDtos.RetryResponse("RabbitMQ unavailable. Event was processed by the "
                    + "local notification fallback.", "FALLBACK_PROCESSED", event.getEventId());
        } catch (Exception ex) {
            event.setStatus(EventLog.Status.FAILED);
            event.setErrorMessage(truncate("Local fallback failed: " + ex.getMessage()));
            eventLogRepository.save(event);
            return new IntegrationDtos.RetryResponse("Retry failed. Check the event error detail.",
                    "FAILED", event.getEventId());
        }
    }

    @Transactional(readOnly = true)
    public IntegrationDtos.SystemInfo systemInfo() {
        DatabaseInfo database = databaseInfo();
        return new IntegrationDtos.SystemInfo(
                "CampusLink Integrated Student and Campus Management System",
                "1.0.0",
                System.getProperty("java.version"),
                System.getProperty("os.name") + " " + System.getProperty("os.version"),
                LocalDateTime.now().toString(),
                String.join(",", System.getProperty("spring.profiles.active", "default")),
                database.connected() ? database.product() + " " + database.version() : "Disconnected",
                rabbitEnabled ? (checkRabbitConnection() ? "Connected" : "Disconnected") : "Disabled"
        );
    }

    private boolean checkRabbitConnection() {
        ConnectionFactory connectionFactory = connectionFactoryProvider.getIfAvailable();
        if (connectionFactory == null) {
            return false;
        }
        try (Connection connection = connectionFactory.createConnection()) {
            return connection != null && connection.isOpen();
        } catch (Exception ex) {
            return false;
        }
    }

    private long queueDepth(String queueName) {
        RabbitAdmin rabbitAdmin = rabbitAdminProvider.getIfAvailable();
        if (rabbitAdmin == null) {
            return 0;
        }
        try {
            QueueInformation info = rabbitAdmin.getQueueInfo(queueName);
            return info != null ? info.getMessageCount() : 0;
        } catch (Exception ex) {
            return 0;
        }
    }

    private DatabaseInfo databaseInfo() {
        try (java.sql.Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            return new DatabaseInfo(true, metaData.getDatabaseProductName(), metaData.getDatabaseProductVersion());
        } catch (Exception ex) {
            return new DatabaseInfo(false, "Unknown", "Unknown");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() > 490 ? value.substring(0, 490) : value;
    }

    private record DatabaseInfo(boolean connected, String product, String version) {
    }
}
