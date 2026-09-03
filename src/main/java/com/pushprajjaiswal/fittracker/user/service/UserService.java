package com.pushprajjaiswal.fittracker.user.service;

import com.pushprajjaiswal.fittracker.user.dto.UserResponse;
import java.util.UUID;

public interface UserService {

    UserResponse getCurrentUser(UUID userId);
}
