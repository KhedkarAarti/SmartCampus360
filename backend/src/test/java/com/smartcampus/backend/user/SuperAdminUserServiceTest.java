package com.smartcampus.backend.user;

import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.security.CurrentUserService;
import com.smartcampus.backend.security.CustomUserDetails;
import com.smartcampus.backend.user.entity.Role;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.UserRepository;
import com.smartcampus.backend.user.service.SuperAdminUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class SuperAdminUserServiceTest {
    private UserRepository users;
    private CurrentUserService currentUser;
    private SuperAdminUserService service;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        currentUser = mock(CurrentUserService.class);
        service = new SuperAdminUserService(users, currentUser);
    }

    @Test
    void cannotDisableCurrentSuperAdminAccount() {
        User administrator = user(4L, RoleName.SUPER_ADMIN);
        when(users.findById(4L)).thenReturn(Optional.of(administrator));
        when(currentUser.getCurrentUser()).thenReturn(new CustomUserDetails(administrator));

        assertThrows(ForbiddenOperationException.class, () -> service.setEnabled(4L, false));
        verify(users, never()).save(any(User.class));
    }

    @Test
    void profileManagedAccountsCannotBeChangedFromUserDirectory() {
        User student = user(9L, RoleName.STUDENT);
        when(users.findById(9L)).thenReturn(Optional.of(student));

        assertThrows(ForbiddenOperationException.class, () -> service.setEnabled(9L, false));
        verify(users, never()).save(any(User.class));
        verifyNoInteractions(currentUser);
    }

    private User user(Long id, RoleName roleName) {
        return User.builder()
                .id(id)
                .fullName("Test account")
                .email("test-" + id + "@example.test")
                .passwordHash("not-returned")
                .role(Role.builder().name(roleName).build())
                .enabled(true)
                .accountNonLocked(true)
                .build();
    }
}
