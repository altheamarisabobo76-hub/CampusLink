package com.campuslink.controller;

import com.campuslink.dto.ClassroomDtos;
import com.campuslink.service.ClassroomService;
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
@RequestMapping("/api/classrooms")
public class ClassroomController {

    private final ClassroomService classroomService;

    public ClassroomController(ClassroomService classroomService) {
        this.classroomService = classroomService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN','INSTRUCTOR')")
    public List<ClassroomDtos.ClassroomResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String roomType) {
        return classroomService.list(q, roomType);
    }

    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN','INSTRUCTOR')")
    public List<ClassroomDtos.ClassroomResponse> all() {
        return classroomService.all();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN','INSTRUCTOR')")
    public ClassroomDtos.ClassroomResponse get(@PathVariable Long id) {
        return classroomService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ClassroomDtos.ClassroomResponse create(
            @Valid @RequestBody ClassroomDtos.ClassroomRequest request) {
        return classroomService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    public ClassroomDtos.ClassroomResponse update(
            @PathVariable Long id,
            @Valid @RequestBody ClassroomDtos.ClassroomRequest request) {
        return classroomService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    public Map<String, String> delete(@PathVariable Long id) {
        classroomService.delete(id);
        return Map.of("message", "Classroom was deleted.");
    }
}
