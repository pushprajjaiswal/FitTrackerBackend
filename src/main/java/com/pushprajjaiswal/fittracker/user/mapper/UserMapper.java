package com.pushprajjaiswal.fittracker.user.mapper;

import com.pushprajjaiswal.fittracker.user.dto.UserResponse;
import com.pushprajjaiswal.fittracker.user.entity.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toResponse(User user);
}
