package com.lakshya.chat.auth.security;

import com.lakshya.chat.user.entity.User;
import com.lakshya.chat.user.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.security.Principal;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    public User getCurrentUser(Principal principal) {

        Long userId = Long.parseLong(principal.getName());

        return userRepository.findById(userId)
                .orElseThrow();
    }
    public User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        Long userId =
                Long.parseLong(authentication.getName());

        return userRepository.findById(userId)
                .orElseThrow();
    }
}