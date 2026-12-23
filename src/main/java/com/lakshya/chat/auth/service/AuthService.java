package com.lakshya.chat.auth.service;

import com.lakshya.chat.auth.dto.*;
import com.lakshya.chat.auth.entity.RefreshToken;
import com.lakshya.chat.auth.exception.InvalidCredentialsException;
import com.lakshya.chat.auth.exception.UserAlreadyExistsException;
import com.lakshya.chat.auth.security.JwtService;
import com.lakshya.chat.user.entity.User;
import com.lakshya.chat.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    public AuthService(UserRepository userRepository , PasswordEncoder passwordEncoder , JwtService jwtService , RefreshTokenService refreshTokenService){
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }
    public LoginResponse login(LoginRequest request){
        Optional<User> user = userRepository.findByEmail(request.email());
        if(user.isEmpty()){
            throw new InvalidCredentialsException("Invalid Credentials");
        }
        boolean password = passwordEncoder.matches(request.password(), user.get().getPasswordHash());
        if(!password) throw new InvalidCredentialsException("Invalid credentials");
        String sessionId = UUID.randomUUID().toString();
        String accessToken =
                jwtService.generateToken(user.get(), sessionId);
        RefreshToken refreshToken =
                refreshTokenService.createRefreshToken(
                        user.get(),
                        sessionId
                );
        return new LoginResponse(
                user.get().getId(),
                user.get().getUsername(),
                user.get().getEmail(),
                accessToken,
                refreshToken.getToken()
        );
    }
    public RegisterResponse register(RegisterRequest register){
        if(userRepository.findByEmail(register.email()).isPresent()){
            throw new UserAlreadyExistsException("Email is already registered");
        }
        if(userRepository.findByUsername(register.username()).isPresent()){
            throw new UserAlreadyExistsException("Username already taken");
        }
        User user = new User();
        user.setEmail(register.email());
        user.setUsername(register.username());
        user.setPasswordHash(passwordEncoder.encode(register.password()));
        user.setRole("ROLE_USER");
        user = userRepository.save(user);
        return RegisterResponse.from(user);
    }
    public RefreshTokenResponse refresh(String token) {
        RefreshToken oldToken =
                refreshTokenService.validateRefreshToken(token);
        RefreshToken newToken =
                refreshTokenService.rotateRefreshToken(token);
        String accessToken =
                jwtService.generateToken(
                        oldToken.getUser(),
                        oldToken.getSessionId()
                );
        return new RefreshTokenResponse(
                accessToken,
                newToken.getToken()
        );
    }
}
