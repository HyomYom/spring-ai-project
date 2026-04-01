package com.arbeitslose.msa.lesson.domain.user.mapper;

import com.arbeitslose.msa.lesson.domain.user.dto.request.UserRequest;
import com.arbeitslose.msa.lesson.domain.user.dto.response.UserResponse;
import com.arbeitslose.msa.lesson.domain.user.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

  UserResponse toUserResponse(User user);

  @Mapping(target = "password", source = "encodedPassword")
  User toEntity(UserRequest request, String encodedPassword);

}
