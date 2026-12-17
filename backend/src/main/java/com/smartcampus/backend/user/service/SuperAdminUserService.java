package com.smartcampus.backend.user.service;

import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.common.exception.ResourceNotFoundException;
import com.smartcampus.backend.common.util.PaginationUtils;
import com.smartcampus.backend.security.CurrentUserService;
import com.smartcampus.backend.user.dto.SuperAdminUserResponse;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class SuperAdminUserService {
    private final UserRepository users;
    private final CurrentUserService currentUser;

    public SuperAdminUserService(UserRepository users, CurrentUserService currentUser) {
        this.users = users;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public PagedResponse<SuperAdminUserResponse> list(
            String search,
            RoleName role,
            Boolean enabled,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        Pageable pageable = PaginationUtils.toPageable(
                page, size, sortBy, sortDir, "fullName", Set.of("id", "fullName", "email", "createdAt"));
        Specification<User> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("fullName")), pattern),
                        builder.like(builder.lower(root.get("email")), pattern)
                ));
            }
            if (role != null) {
                predicates.add(builder.equal(root.get("role").get("name"), role));
            }
            if (enabled != null) {
                predicates.add(builder.equal(root.get("enabled"), enabled));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        return PagedResponse.from(users.findAll(specification, pageable).map(this::toResponse));
    }

    @Transactional
    public SuperAdminUserResponse setEnabled(Long userId, boolean enabled) {
        User user = users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        if (user.getRole().getName() == RoleName.STUDENT || user.getRole().getName() == RoleName.FACULTY) {
            throw new ForbiddenOperationException(
                    "Manage student and faculty account access through their profile status.");
        }
        if (!enabled && user.getId().equals(currentUser.getCurrentUser().getId())) {
            throw new ForbiddenOperationException("You cannot disable your own administrator account.");
        }
        user.setEnabled(enabled);
        return toResponse(users.save(user));
    }

    private SuperAdminUserResponse toResponse(User user) {
        return new SuperAdminUserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().getName(),
                user.isEnabled(),
                user.isAccountNonLocked(),
                user.getCreatedAt()
        );
    }
}
