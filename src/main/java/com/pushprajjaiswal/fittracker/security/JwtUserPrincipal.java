package com.pushprajjaiswal.fittracker.security;

import com.pushprajjaiswal.fittracker.user.enums.Role;
import java.util.UUID;

/**
 * The Spring Security principal for every authenticated request, built
 * directly from JWT claims by {@code JwtAuthenticationFilter} with no
 * database lookup. Controllers that only need identity/role for an
 * authorization decision never need to touch {@code UserRepository}.
 */
public record JwtUserPrincipal(UUID userId, String email, Role role) {
}
