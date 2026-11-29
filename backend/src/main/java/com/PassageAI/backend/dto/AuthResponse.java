package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.User;

public record AuthResponse(
        String token,
        String tokenType,
        UserResponse user) {

    public static AuthResponse bearer(String token, User user) {
        return new AuthResponse(token, "Bearer", UserResponse.from(user));
    }
}
