package com.PassageAI.backend.security;

import com.PassageAI.backend.entity.Role;
import java.util.UUID;

/**
 * Authenticated principal extracted from a signed JWT.
 */
public record UserPrincipal(UUID id, String email, Role role) {
}
