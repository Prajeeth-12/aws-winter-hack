package com.blanketrun.user.service;

import com.blanketrun.common.dto.PageResponse;
import com.blanketrun.user.dto.CreateUserRequest;
import com.blanketrun.user.dto.UserResponse;
import com.blanketrun.user.entity.Role;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface UserService {
    UserResponse getByEmail(String email);

    UserResponse getById(UUID id);

    PageResponse<UserResponse> listUsers(Role role, Pageable pageable);

    UserResponse createUser(CreateUserRequest request);

    UserResponse updateUserStatus(UUID id, boolean active, String currentAdminEmail);
}
