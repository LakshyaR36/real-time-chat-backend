package com.lakshya.chat.auth.dto;

import com.lakshya.chat.user.entity.User;

public record RegisterResponse(
        Long id,
        String username,
        String email
) {
    public static RegisterResponse from(User user){
        return new RegisterResponse(
          user.getId(),
          user.getUsername(),
          user.getEmail()
        );
    }
}