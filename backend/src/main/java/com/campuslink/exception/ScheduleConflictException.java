package com.campuslink.exception;

/**
 * Raised when an enrollment would create an overlapping class schedule,
 * a duplicate subject, or a classroom / instructor booking clash.
 */
public class ScheduleConflictException extends BadRequestException {
    public ScheduleConflictException(String message) {
        super(message);
    }
}
