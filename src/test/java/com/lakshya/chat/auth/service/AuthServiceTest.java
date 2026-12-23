
package com.lakshya.chat.auth.service;

import com.lakshya.chat.auth.dto.*;
import com.lakshya.chat.auth.entity.RefreshToken;
import com.lakshya.chat.auth.exception.InvalidCredentialsException;
import com.lakshya.chat.auth.exception.UserAlreadyExistsException;
import com.lakshya.chat.auth.security.JwtService;
import com.lakshya.chat.user.entity.User;
import com.lakshya.chat.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_ShouldSaveUser_WhenDetailsAreValid() {

        RegisterRequest request = new RegisterRequest(
                "test@example.com",
                "lakshya",
                "password123"
        );

        when(userRepository.findByEmail(request.email()))
                .thenReturn(Optional.empty());

        when(userRepository.findByUsername(request.username()))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode(request.password()))
                .thenReturn("hashedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    user.setId(1L);
                    return user;
                });

        RegisterResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("lakshya", response.username());
        assertEquals("test@example.com", response.email());

        ArgumentCaptor<User> captor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(captor.capture());

        User savedUser = captor.getValue();

        assertEquals("hashedPassword", savedUser.getPasswordHash());
        assertEquals("ROLE_USER", savedUser.getRole());

        verify(passwordEncoder).encode("password123");
    }

    @Test
    void register_ShouldThrowException_WhenEmailAlreadyExists() {

        RegisterRequest request = new RegisterRequest(
                "test@example.com",
                "lakshya",
                "password123"
        );

        User existingUser = new User();
        existingUser.setEmail(request.email());

        when(userRepository.findByEmail(request.email()))
                .thenReturn(Optional.of(existingUser));

        assertThrows(
                UserAlreadyExistsException.class,
                () -> authService.register(request)
        );

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(any(String.class));
    }

    @Test
    void login_ShouldReturnTokens_WhenCredentialsAreValid() {

        LoginRequest request = new LoginRequest(
                "test@example.com",
                "password123"
        );

        User user = new User();
        user.setId(1L);
        user.setUsername("lakshya");
        user.setEmail("test@example.com");
        user.setPasswordHash("hashedPassword");

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken("refresh-token");
        refreshToken.setUser(user);

        when(userRepository.findByEmail(request.email()))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                request.password(),
                user.getPasswordHash()
        )).thenReturn(true);

        when(jwtService.generateToken(eq(user), anyString()))
                .thenReturn("new-access-token");

        when(refreshTokenService.createRefreshToken(eq(user), anyString()))
                .thenReturn(refreshToken);

        LoginResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("lakshya", response.username());
        assertEquals("test@example.com", response.email());
        assertEquals("new-access-token", response.accessToken());
        assertEquals("refresh-token", response.refreshToken());

        verify(passwordEncoder).matches(
                "password123",
                "hashedPassword"
        );

        verify(jwtService).generateToken(eq(user), anyString());

        verify(refreshTokenService)
                .createRefreshToken(eq(user), anyString());
    }

    @Test
    void login_ShouldThrowException_WhenPasswordIsIncorrect() {

        LoginRequest request = new LoginRequest(
                "test@example.com",
                "wrongPassword"
        );

        User user = new User();
        user.setEmail("test@example.com");
        user.setPasswordHash("hashedPassword");

        when(userRepository.findByEmail(request.email()))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                request.password(),
                user.getPasswordHash()
        )).thenReturn(false);

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(request)
        );

        verify(jwtService, never())
                .generateToken(any(User.class), anyString());

        verify(refreshTokenService, never())
                .createRefreshToken(any(User.class), anyString());
    }

    @Test
    void refresh_ShouldReturnNewTokens_WhenRefreshTokenIsValid() {

        String oldTokenValue = "old-refresh-token";

        User user = new User();
        user.setId(1L);
        user.setUsername("lakshya");
        user.setEmail("test@example.com");

        RefreshToken oldToken = new RefreshToken();
        oldToken.setToken(oldTokenValue);
        oldToken.setUser(user);

        RefreshToken newToken = new RefreshToken();
        newToken.setToken("new-refresh-token");
        newToken.setUser(user);

        when(refreshTokenService.validateRefreshToken(oldTokenValue))
                .thenReturn(oldToken);

        when(refreshTokenService.rotateRefreshToken(oldTokenValue))
                .thenReturn(newToken);

        when(jwtService.generateToken(eq(user), isNull()))
                .thenReturn("new-access-token");

        RefreshTokenResponse response = authService.refresh(oldTokenValue);

        assertNotNull(response);
        assertEquals("new-access-token", response.accessToken());
        assertEquals("new-refresh-token", response.refreshToken());

        verify(refreshTokenService).validateRefreshToken(oldTokenValue);
        verify(refreshTokenService).rotateRefreshToken(oldTokenValue);
        verify(jwtService).generateToken(eq(user), isNull());
    }
}
