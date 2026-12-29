package com.pushprajjaiswal.fittracker.progress.mapper;

import com.pushprajjaiswal.fittracker.progress.dto.WeightLogResponse;
import com.pushprajjaiswal.fittracker.progress.entity.WeightLog;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface WeightLogMapper {

    WeightLogResponse toResponse(WeightLog weightLog);
}
