package com.campuslink.controller;

import com.campuslink.dto.StudentDtos;
import com.campuslink.service.StudentService;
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
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN','INSTRUCTOR')")
    public List<StudentDtos.StudentResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String program,
            @RequestParam(required = false) Integer yearLevel) {
        return studentService.list(q, program, yearLevel);
    }

    @GetMapping("/options")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN','INSTRUCTOR')")
    public List<StudentDtos.StudentOption> options() {
        return studentService.options();
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentDtos.StudentResponse me() {
        return studentService.me();
    }

    @GetMapping("/{id}")
    public StudentDtos.StudentResponse get(@PathVariable Long id) {
        return studentService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public StudentDtos.StudentResponse create(@Valid @RequestBody StudentDtos.StudentRequest request) {
        return studentService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    public StudentDtos.StudentResponse update(@PathVariable Long id,
                                              @Valid @RequestBody StudentDtos.StudentRequest request) {
        return studentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    public Map<String, String> delete(@PathVariable Long id) {
        studentService.delete(id);
        return Map.of("message", "Student and related academic records were deleted.");
    }
}
