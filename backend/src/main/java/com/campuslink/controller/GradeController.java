package com.campuslink.controller;

import com.campuslink.dto.GradeDtos;
import com.campuslink.service.GradeService;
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
@RequestMapping("/api/grades")
public class GradeController {

    private final GradeService gradeService;

    public GradeController(GradeService gradeService) {
        this.gradeService = gradeService;
    }

    @GetMapping
    public List<GradeDtos.GradeResponse> list(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) Long scheduleId,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) String remarks) {
        return gradeService.list(studentId, scheduleId, subjectId, semester, academicYear, remarks);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public List<GradeDtos.GradeResponse> myGrades() {
        return gradeService.myGrades();
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN','INSTRUCTOR')")
    public List<GradeDtos.GradeSummaryRow> summary() {
        return gradeService.summaryByStudent();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN','SYSTEM_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public GradeDtos.GradeResponse create(@Valid @RequestBody GradeDtos.GradeRequest request) {
        return gradeService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN','SYSTEM_ADMIN')")
    public GradeDtos.GradeResponse update(@PathVariable Long id,
                                          @Valid @RequestBody GradeDtos.GradeRequest request) {
        return gradeService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN','SYSTEM_ADMIN')")
    public Map<String, String> delete(@PathVariable Long id) {
        gradeService.delete(id);
        return Map.of("message", "Grade record was deleted.");
    }
}
