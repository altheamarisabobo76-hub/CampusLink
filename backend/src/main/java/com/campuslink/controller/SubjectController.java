package com.campuslink.controller;

import com.campuslink.dto.SubjectDtos;
import com.campuslink.service.SubjectService;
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
@RequestMapping("/api/subjects")
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @GetMapping
    public List<SubjectDtos.SubjectResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String program,
            @RequestParam(required = false) String semester) {
        return subjectService.list(q, program, semester);
    }

    @GetMapping("/options")
    public List<SubjectDtos.SubjectOption> options() {
        return subjectService.options();
    }

    @GetMapping("/{id}")
    public SubjectDtos.SubjectResponse get(@PathVariable Long id) {
        return subjectService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectDtos.SubjectResponse create(@Valid @RequestBody SubjectDtos.SubjectRequest request) {
        return subjectService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    public SubjectDtos.SubjectResponse update(@PathVariable Long id,
                                              @Valid @RequestBody SubjectDtos.SubjectRequest request) {
        return subjectService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    public Map<String, String> delete(@PathVariable Long id) {
        subjectService.delete(id);
        return Map.of("message", "Subject was deleted.");
    }
}
