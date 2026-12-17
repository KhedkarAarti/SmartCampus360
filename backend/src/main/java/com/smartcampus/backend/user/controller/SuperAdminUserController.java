package com.smartcampus.backend.user.controller;

import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.user.dto.SuperAdminUserResponse;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.service.SuperAdminUserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/super-admin/users")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class SuperAdminUserController {
    private final SuperAdminUserService service;

    public SuperAdminUserController(SuperAdminUserService service) {
        this.service = service;
    }

    @GetMapping
    public PagedResponse<SuperAdminUserResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) RoleName role,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "fullName") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        return service.list(search, role, enabled, page, size, sortBy, sortDir);
    }

    @PatchMapping("/{userId}/enabled")
    public SuperAdminUserResponse setEnabled(
            @PathVariable Long userId,
            @RequestParam boolean enabled
    ) {
        return service.setEnabled(userId, enabled);
    }
}
