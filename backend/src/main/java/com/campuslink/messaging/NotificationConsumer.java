package com.campuslink.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.rabbitmq.enabled", havingValue = "true", matchIfMissing = true)
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    private final EventProcessor eventProcessor;
    private final EventLogService eventLogService;

    public NotificationConsumer(EventProcessor eventProcessor, EventLogService eventLogService) {
        this.eventProcessor = eventProcessor;
        this.eventLogService = eventLogService;
    }

    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_QUEUE)
    @Transactional
    public void consume(EventEnvelope event) {
        if (event == null || event.eventId() == null) {
            return;
        }
        try {
            if (eventLogService.isConsumed(event.eventId())) {
                log.debug("Skipping duplicate event {}", event.eventId());
                return;
            }
            eventProcessor.process(event);
            eventLogService.markConsumed(event.eventId());
            log.info("Consumed event {} ({})", event.eventId(), event.eventType());
        } catch (Exception ex) {
            log.error("Failed to process event {}", event.eventId(), ex);
            eventLogService.markFailed(event.eventId(), ex.getMessage());
            throw new AmqpRejectAndDontRequeueException("Event processing failed", ex);
        }
    }
}
