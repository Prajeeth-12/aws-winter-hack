package com.blanketrun.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blanketrun.auth.dto.AuthResponse;
import com.blanketrun.auth.dto.LoginRequest;
import com.blanketrun.auth.dto.RefreshTokenRequest;
import com.blanketrun.auth.dto.RegisterRequest;
import com.blanketrun.auth.entity.RefreshToken;
import com.blanketrun.auth.repository.RefreshTokenRepository;
import com.blanketrun.common.exception.BadRequestException;
import com.blanketrun.common.exception.ConflictException;
import com.blanketrun.common.exception.UnauthorizedException;
import com.blanketrun.config.JwtProperties;
import com.blanketrun.user.dto.UserResponse;
import com.blanketrun.user.entity.Role;
import com.blanketrun.user.entity.User;
import com.blanketrun.user.mapper.UserMapper;
import com.blanketrun.user.repository.UserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;
    @Mock
    private UserMapper userMapper;

    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        JwtProperties jwtProperties = new JwtProperties("test-secret-that-is-over-32-characters-long", 900000L, 604800000L);
        authService = new AuthServiceImpl(
                userRepository,
                refreshTokenRepository,
                passwordEncoder,
                authenticationManager,
                jwtService,
                jwtProperties,
                userMapper
        );
    }

    @Test
    void registerShouldRejectAdminRole() {
        RegisterRequest request = new RegisterRequest("admin@example.com", "Password123!", "Admin", null, Role.ADMIN);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("ADMIN");
    }

    @Test
    void registerShouldRejectDuplicateEmail() {
        RegisterRequest request = new RegisterRequest("vol@example.com", "Password123!", "Volunteer", null, Role.DELIVERY_VOLUNTEER);
        when(userRepository.existsByEmailIgnoreCase("vol@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void registerShouldSaveUserAndReturnTokens() {
        RegisterRequest request = new RegisterRequest("Vol@Example.com", "Password123!", "Volunteer One", "555-0100", Role.DELIVERY_VOLUNTEER);
        UUID userId = UUID.randomUUID();

        when(userRepository.existsByEmailIgnoreCase("vol@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123!")).thenReturn("encoded-hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(userId);
            return u;
        });
        when(jwtService.generateAccessToken(any(User.class))).thenReturn("access-jwt");
        when(jwtService.getAccessExpirationSeconds()).thenReturn(900L);
        when(userMapper.toResponse(any(User.class))).thenReturn(
                new UserResponse(userId, "vol@example.com", "Volunteer One", "555-0100", Role.DELIVERY_VOLUNTEER, true, Instant.now(), Instant.now())
        );

        AuthResponse response = authService.register(request);

        assertThat(response.accessToken()).isEqualTo("access-jwt");
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().email()).isEqualTo("vol@example.com");
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void loginShouldRejectDeactivatedUser() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("vol@example.com");
        user.setActive(false);

        when(userRepository.findByEmailIgnoreCase("vol@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("vol@example.com", "Password123!")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("deactivated");

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    void refreshShouldRejectRevokedToken() {
        RefreshToken token = new RefreshToken();
        token.setRevokedAt(Instant.now().minusSeconds(10));
        token.setExpiresAt(Instant.now().plusSeconds(1000));

        when(refreshTokenRepository.findByTokenHashForUpdate(any())).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("some-token")))
                .isInstanceOf(UnauthorizedException.class);
    }
}
