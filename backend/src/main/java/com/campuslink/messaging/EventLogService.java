package com.campuslink.messaging;

import com.campuslink.entity.EventLog;
import com.campuslink.repository.EventLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class EventLogService {

    private final EventLogRepository eventLogRepository;

    public EventLogService(EventLogRepository eventLogRepository) {
        this.eventLogRepository = eventLogRepository;
    }

    @Transactional
    public EventLog markPublished(EventEnvelope envelope, String payload) {
        EventLog eventLog = eventLogRepository.findByEventId(envelope.eventId()).orElseGet(EventLog::new);
        eventLog.setEventId(envelope.eventId());
        eventLog.setEventType(envelope.eventType());
        eventLog.setRoutingKey(envelope.eventType());
        eventLog.setPayload(payload);
        eventLog.setStatus(EventLog.Status.PUBLISHED);
        eventLog.setErrorMessage(null);
        return eventLogRepository.save(eventLog);
    }

    @Transactional
    public void markConsumed(String eventId) {
        eventLogRepository.findByEventId(eventId).ifPresent(eventLog -> {
            if (eventLog.getStatus() != EventLog.Status.CONSUMED) {
                eventLog.setStatus(EventLog.Status.CONSUMED);
                eventLog.setConsumedAt(LocalDateTime.now());
                eventLog.setErrorMessage(null);
                eventLogRepository.save(eventLog);
            }
        });
    }

    @Transactional
    public void markFallbackProcessed(String eventId) {
        eventLogRepository.findByEventId(eventId).ifPresent(eventLog -> {
            eventLog.setStatus(EventLog.Status.FALLBACK_PROCESSED);
            eventLog.setConsumedAt(LocalDateTime.now());
            eventLog.setErrorMessage(null);
            eventLogRepository.save(eventLog);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(String eventId, String errorMessage) {
        eventLogRepository.findByEventId(eventId).ifPresent(eventLog -> {
            eventLog.setStatus(EventLog.Status.FAILED);
            eventLog.setErrorMessage(errorMessage != null && errorMessage.length() > 490
                    ? errorMessage.substring(0, 490) : errorMessage);
            eventLogRepository.save(eventLog);
        });
    }

    @Transactional(readOnly = true)
    public boolean isConsumed(String eventId) {
        return eventLogRepository.findByEventId(eventId)
                .map(eventLog -> eventLog.getStatus() == EventLog.Status.CONSUMED)
                .orElse(false);
    }
}
