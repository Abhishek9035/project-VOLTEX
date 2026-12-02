package com.voltex.userservice.service;

import com.voltex.userservice.dto.*;

public interface UserService {

    UserResponse registerUser(UserRequest request);

    UserResponse getProfile(Long userId);

    UserResponse updateProfile(Long userId, UpdateProfileRequest request);

    void deactivateAccount(Long userId);

    void changePassword(Long userId, ChangePasswordRequest request);

    LoginResponse login(LoginRequest request);
}
