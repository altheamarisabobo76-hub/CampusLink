package com.campuslink.dto;

import com.campuslink.entity.Classroom;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class ClassroomDtos {

    private ClassroomDtos() {
    }

    public record ClassroomRequest(
            @NotBlank(message = "Room code is required") @Size(max = 20) String roomCode,
            @NotBlank(message = "Room name is required") @Size(max = 100) String roomName,
            String building,
            @NotNull(message = "Capacity is required") @Min(1) Integer capacity,
            String roomType
    ) {
    }

    public record ClassroomResponse(
            Long id,
            String roomCode,
            String roomName,
            String building,
            Integer capacity,
            String roomType,
            LocalDateTime createdAt
    ) {
        public static ClassroomResponse from(Classroom classroom) {
            return new ClassroomResponse(
                    classroom.getId(),
                    classroom.getRoomCode(),
                    classroom.getRoomName(),
                    classroom.getBuilding(),
                    classroom.getCapacity(),
                    classroom.getRoomType(),
                    classroom.getCreatedAt()
            );
        }
    }
}
