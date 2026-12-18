package com.blanketrun.user.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.blanketrun.auth.repository.RefreshTokenRepository;
import com.blanketrun.common.exception.BadRequestException;
import com.blanketrun.common.exception.ConflictException;
import com.blanketrun.user.dto.CreateUserRequest;
import com.blanketrun.user.entity.Role;
import com.blanketrun.user.entity.User;
import com.blanketrun.user.mapper.UserMapper;
import com.blanketrun.user.repository.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private UserMapper userMapper;
    @Mock
    private PasswordEncoder passwordEncoder;

    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl(userRepository, refreshTokenRepository, userMapper, passwordEncoder);
    }

    @Test
    void createUserShouldRejectDuplicateEmail() {
        CreateUserRequest request = new CreateUserRequest("dup@example.com", "Password123!", "Dup User", null, Role.SHELTER_MANAGER);
        when(userRepository.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(request))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void updateUserStatusShouldPreventAdminSelfDeactivation() {
        UUID id = UUID.randomUUID();
        User admin = new User();
        admin.setId(id);
        admin.setEmail("admin@blanketrun.org");
        admin.setRole(Role.ADMIN);

        when(userRepository.findById(id)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> userService.updateUserStatus(id, false, "admin@blanketrun.org"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("own account");
    }
}
