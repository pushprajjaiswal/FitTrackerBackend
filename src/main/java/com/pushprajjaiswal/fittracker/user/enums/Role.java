package com.pushprajjaiswal.fittracker.user.enums;

/**
 * Every role the platform will ever need, defined now even though only
 * {@link #OWNER} is issued today (to the single self-registered personal
 * user). Modeling the full future set up front means the JWT claim shape,
 * {@code JwtUserPrincipal}, and every {@code hasRole(...)} check written
 * against it never need to change when gym multi-tenancy introduces the
 * other roles - only the code that *assigns* roles changes.
 */
public enum Role {
    OWNER,
    ADMIN,
    TRAINER,
    MEMBER,
    RECEPTIONIST,
    NUTRITIONIST
}
