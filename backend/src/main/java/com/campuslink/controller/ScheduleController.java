package com.campuslink.controller;

import com.campuslink.dto.ScheduleDtos;
import com.campuslink.service.ScheduleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/schedules")
public class ScheduleController {

    private final ScheduleService scheduleService;

    public ScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public List<ScheduleDtos.ScheduleResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long instructorId,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) Long classroomId,
            @RequestParam(required = false) String section,
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) String day,
            @RequestParam(required = false) String status) {
        return scheduleService.list(q, instructorId, subjectId, classroomId, section,
                semester, academicYear, day, status);
    }

    @GetMapping("/my")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','STUDENT')")
    public List<ScheduleDtos.ScheduleResponse> my() {
        return scheduleService.my();
    }

    @GetMapping("/today")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','STUDENT')")
    public List<ScheduleDtos.ScheduleResponse> today() {
        return scheduleService.today();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','STUDENT')")
    public ScheduleDtos.ScheduleResponse get(@PathVariable Long id) {
        return scheduleService.get(id);
    }

    @GetMapping("/{id}/students")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public List<ScheduleDtos.ScheduleStudentResponse> students(@PathVariable Long id) {
        return scheduleService.students(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ScheduleDtos.ScheduleResponse create(@Valid @RequestBody ScheduleDtos.ScheduleRequest request) {
        return scheduleService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ScheduleDtos.ScheduleResponse update(@PathVariable Long id,
                                                @Valid @RequestBody ScheduleDtos.ScheduleRequest request) {
        return scheduleService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> delete(@PathVariable Long id) {
        scheduleService.delete(id);
        return Map.of("message", "Schedule was deleted.");
    }
}
