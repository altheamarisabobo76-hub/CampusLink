package com.campuslink.controller;

import com.campuslink.dto.InstructorDtos;
import com.campuslink.service.InstructorService;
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
@RequestMapping("/api/instructors")
public class InstructorController {

    private final InstructorService instructorService;

    public InstructorController(InstructorService instructorService) {
        this.instructorService = instructorService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN','INSTRUCTOR')")
    public List<InstructorDtos.InstructorResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String department) {
        return instructorService.list(q, department);
    }

    @GetMapping("/options")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN','INSTRUCTOR')")
    public List<InstructorDtos.InstructorOption> options() {
        return instructorService.options();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN','INSTRUCTOR')")
    public InstructorDtos.InstructorResponse get(@PathVariable Long id) {
        return instructorService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public InstructorDtos.InstructorResponse create(
            @Valid @RequestBody InstructorDtos.InstructorRequest request) {
        return instructorService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    public InstructorDtos.InstructorResponse update(
            @PathVariable Long id,
            @Valid @RequestBody InstructorDtos.InstructorRequest request) {
        return instructorService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    public Map<String, String> delete(@PathVariable Long id) {
        instructorService.delete(id);
        return Map.of("message", "Instructor account was deleted.");
    }
}
