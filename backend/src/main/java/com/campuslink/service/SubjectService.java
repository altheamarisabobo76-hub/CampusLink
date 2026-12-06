package com.campuslink.service;

import com.campuslink.dto.SubjectDtos;
import com.campuslink.entity.Subject;
import com.campuslink.exception.BadRequestException;
import com.campuslink.exception.ResourceNotFoundException;
import com.campuslink.repository.ScheduleRepository;
import com.campuslink.repository.SubjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final ScheduleRepository scheduleRepository;
    private final ActivityLogService activityLogService;

    public SubjectService(SubjectRepository subjectRepository,
                          ScheduleRepository scheduleRepository,
                          ActivityLogService activityLogService) {
        this.subjectRepository = subjectRepository;
        this.scheduleRepository = scheduleRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<SubjectDtos.SubjectResponse> list(String q, String program, String semester) {
        return subjectRepository.search(blankToNull(q), blankToNull(program), blankToNull(semester))
                .stream().map(SubjectDtos.SubjectResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<SubjectDtos.SubjectOption> options() {
        return subjectRepository.findAllByOrderBySubjectCodeAsc()
                .stream().map(SubjectDtos.SubjectOption::from).toList();
    }

    @Transactional(readOnly = true)
    public SubjectDtos.SubjectResponse get(Long id) {
        return SubjectDtos.SubjectResponse.from(findSubject(id));
    }

    @Transactional
    public SubjectDtos.SubjectResponse create(SubjectDtos.SubjectRequest request) {
        String code = request.subjectCode().trim().toUpperCase();
        if (subjectRepository.existsBySubjectCode(code)) {
            throw new BadRequestException("Subject code already exists.");
        }
        Subject subject = new Subject();
        subject.setSubjectCode(code);
        applyFields(subject, request);
        subjectRepository.save(subject);
        activityLogService.recordCurrent("SUBJECT_CREATE", "Subject", subject.getId(),
                "Created subject " + subject.getSubjectCode());
        return SubjectDtos.SubjectResponse.from(subject);
    }

    @Transactional
    public SubjectDtos.SubjectResponse update(Long id, SubjectDtos.SubjectRequest request) {
        Subject subject = findSubject(id);
        String code = request.subjectCode().trim().toUpperCase();
        if (!subject.getSubjectCode().equalsIgnoreCase(code) && subjectRepository.existsBySubjectCode(code)) {
            throw new BadRequestException("Subject code already exists.");
        }
        subject.setSubjectCode(code);
        applyFields(subject, request);
        subjectRepository.save(subject);
        activityLogService.recordCurrent("SUBJECT_UPDATE", "Subject", subject.getId(),
                "Updated subject " + subject.getSubjectCode());
        return SubjectDtos.SubjectResponse.from(subject);
    }

    @Transactional
    public void delete(Long id) {
        Subject subject = findSubject(id);
        if (scheduleRepository.countBySubjectId(id) > 0) {
            throw new BadRequestException("Cannot delete a subject that is used by class schedules.");
        }
        subjectRepository.delete(subject);
        activityLogService.recordCurrent("SUBJECT_DELETE", "Subject", id,
                "Deleted subject " + subject.getSubjectCode());
    }

    @Transactional(readOnly = true)
    public Subject findSubject(Long id) {
        return subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
    }

    private void applyFields(Subject subject, SubjectDtos.SubjectRequest request) {
        subject.setSubjectName(request.subjectName().trim());
        subject.setDescription(blankToNull(request.description()));
        subject.setUnits(request.units());
        subject.setProgram(blankToNull(request.program()));
        subject.setSemester(blankToNull(request.semester()));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
