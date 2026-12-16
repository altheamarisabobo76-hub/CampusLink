package com.campuslink.controller;

import com.campuslink.dto.UserDtos;
import com.campuslink.service.UserService;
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
@RequestMapping("/api/users")
@PreAuthorize("hasRole('SYSTEM_ADMIN')")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserDtos.UserSummary> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status) {
        return userService.list(q, role, status);
    }

    @GetMapping("/roles")
    public List<UserDtos.RoleSummary> roles() {
        return userService.roles();
    }

    @GetMapping("/{id}")
    public UserDtos.UserSummary get(@PathVariable Long id) {
        return userService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDtos.UserSummary create(@Valid @RequestBody UserDtos.UserRequest request) {
        return userService.create(request);
    }

    @PutMapping("/{id}")
    public UserDtos.UserSummary update(@PathVariable Long id,
                                       @Valid @RequestBody UserDtos.UserRequest request) {
        return userService.update(id, request);
    }

    @PutMapping("/{id}/status")
    public UserDtos.UserSummary updateStatus(@PathVariable Long id,
                                             @Valid @RequestBody UserDtos.StatusUpdateRequest request) {
        return userService.updateStatus(id, request);
    }

    @PutMapping("/{id}/reset-password")
    public Map<String, String> resetPassword(@PathVariable Long id,
                                             @Valid @RequestBody UserDtos.ResetPasswordRequest request) {
        userService.resetPassword(id, request);
        return Map.of("message", "User password was reset.");
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Long id) {
        userService.delete(id);
        return Map.of("message", "User account was deleted.");
    }
}
