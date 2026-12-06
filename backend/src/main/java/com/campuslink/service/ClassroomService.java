package com.campuslink.service;

import com.campuslink.dto.ClassroomDtos;
import com.campuslink.entity.Classroom;
import com.campuslink.exception.BadRequestException;
import com.campuslink.exception.ResourceNotFoundException;
import com.campuslink.repository.ClassroomRepository;
import com.campuslink.repository.ScheduleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClassroomService {

    private final ClassroomRepository classroomRepository;
    private final ScheduleRepository scheduleRepository;
    private final ActivityLogService activityLogService;

    public ClassroomService(ClassroomRepository classroomRepository,
                            ScheduleRepository scheduleRepository,
                            ActivityLogService activityLogService) {
        this.classroomRepository = classroomRepository;
        this.scheduleRepository = scheduleRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<ClassroomDtos.ClassroomResponse> list(String q, String roomType) {
        return classroomRepository.search(blankToNull(q), blankToNull(roomType))
                .stream().map(ClassroomDtos.ClassroomResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ClassroomDtos.ClassroomResponse> all() {
        return classroomRepository.findAllByOrderByRoomCodeAsc()
                .stream().map(ClassroomDtos.ClassroomResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ClassroomDtos.ClassroomResponse get(Long id) {
        return ClassroomDtos.ClassroomResponse.from(findClassroom(id));
    }

    @Transactional
    public ClassroomDtos.ClassroomResponse create(ClassroomDtos.ClassroomRequest request) {
        String code = request.roomCode().trim().toUpperCase();
        if (classroomRepository.existsByRoomCode(code)) {
            throw new BadRequestException("Room code already exists.");
        }
        Classroom classroom = new Classroom();
        classroom.setRoomCode(code);
        applyFields(classroom, request);
        classroomRepository.save(classroom);
        activityLogService.recordCurrent("CLASSROOM_CREATE", "Classroom", classroom.getId(),
                "Created classroom " + classroom.getRoomCode());
        return ClassroomDtos.ClassroomResponse.from(classroom);
    }

    @Transactional
    public ClassroomDtos.ClassroomResponse update(Long id, ClassroomDtos.ClassroomRequest request) {
        Classroom classroom = findClassroom(id);
        String code = request.roomCode().trim().toUpperCase();
        if (!classroom.getRoomCode().equalsIgnoreCase(code) && classroomRepository.existsByRoomCode(code)) {
            throw new BadRequestException("Room code already exists.");
        }
        classroom.setRoomCode(code);
        applyFields(classroom, request);
        classroomRepository.save(classroom);
        activityLogService.recordCurrent("CLASSROOM_UPDATE", "Classroom", classroom.getId(),
                "Updated classroom " + classroom.getRoomCode());
        return ClassroomDtos.ClassroomResponse.from(classroom);
    }

    @Transactional
    public void delete(Long id) {
        Classroom classroom = findClassroom(id);
        if (scheduleRepository.countByClassroomId(id) > 0) {
            throw new BadRequestException("Cannot delete a classroom that is used by class schedules.");
        }
        classroomRepository.delete(classroom);
        activityLogService.recordCurrent("CLASSROOM_DELETE", "Classroom", id,
                "Deleted classroom " + classroom.getRoomCode());
    }

    @Transactional(readOnly = true)
    public Classroom findClassroom(Long id) {
        return classroomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Classroom not found."));
    }

    private void applyFields(Classroom classroom, ClassroomDtos.ClassroomRequest request) {
        classroom.setRoomName(request.roomName().trim());
        classroom.setBuilding(blankToNull(request.building()));
        classroom.setCapacity(request.capacity());
        classroom.setRoomType(blankToNull(request.roomType()));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
