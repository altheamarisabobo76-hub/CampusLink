package com.campuslink.controller;

import com.campuslink.dto.UserDtos;
import com.campuslink.exception.BadRequestException;
import com.campuslink.security.CurrentUserService;
import com.campuslink.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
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
@PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
public class UserController {

    private final UserService userService;
    private final CurrentUserService currentUserService;

    public UserController(UserService userService, CurrentUserService currentUserService) {
        this.userService = userService;
        this.currentUserService = currentUserService;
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
        UserDtos.UserSummary user = userService.get(id);
        assertCanManage(user);
        return user;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDtos.UserSummary create(@Valid @RequestBody UserDtos.UserRequest request) {
        assertRoleAllowed(request.role());
        return userService.create(request);
    }

    @PutMapping("/{id}")
    public UserDtos.UserSummary update(@PathVariable Long id,
                                       @Valid @RequestBody UserDtos.UserRequest request) {
        assertCanManage(userService.get(id));
        assertRoleAllowed(request.role());
        return userService.update(id, request);
    }

    @PutMapping("/{id}/status")
    public UserDtos.UserSummary updateStatus(@PathVariable Long id,
                                             @Valid @RequestBody UserDtos.StatusUpdateRequest request) {
        assertCanManage(userService.get(id));
        return userService.updateStatus(id, request);
    }

    @PutMapping("/{id}/reset-password")
    public Map<String, String> resetPassword(@PathVariable Long id,
                                             @Valid @RequestBody UserDtos.ResetPasswordRequest request) {
        assertCanManage(userService.get(id));
        userService.resetPassword(id, request);
        return Map.of("message", "User password was reset.");
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Long id) {
        assertCanManage(userService.get(id));
        userService.delete(id);
        return Map.of("message", "User account was deleted.");
    }

    private void assertRoleAllowed(String role) {
        if (currentUserService.isAdministrator()) {
            String value = role == null ? "" : role.trim().toUpperCase();
            if (value.equals("ADMIN") || value.equals("SYSTEM_ADMIN")) {
                throw new AccessDeniedException("Only a system administrator can manage administrator accounts.");
            }
        }
    }

    private void assertCanManage(UserDtos.UserSummary user) {
        if (currentUserService.isAdministrator() && user != null
                && ("ADMIN".equals(user.role()) || "SYSTEM_ADMIN".equals(user.role()))) {
            throw new AccessDeniedException("Only a system administrator can manage administrator accounts.");
        }
    }
}
