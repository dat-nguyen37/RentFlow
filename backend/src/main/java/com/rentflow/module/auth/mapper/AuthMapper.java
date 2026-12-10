package com.rentflow.module.auth.mapper;

import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.dto.UserProfileResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AuthMapper {

    UserProfileResponse toUserProfile(User user);
}
