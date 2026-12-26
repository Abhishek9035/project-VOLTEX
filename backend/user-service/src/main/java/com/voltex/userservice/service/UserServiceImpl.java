package com.voltex.userservice.service;

import com.voltex.userservice.dto.ChangePasswordRequest;
import com.voltex.userservice.dto.LoginRequest;
import com.voltex.userservice.dto.LoginResponse;
import com.voltex.userservice.dto.UpdateProfileRequest;
import com.voltex.userservice.dto.UserRequest;
import com.voltex.userservice.dto.UserResponse;
import com.voltex.userservice.entity.User;
import com.voltex.userservice.enums.UserRole;
import com.voltex.userservice.exception.DuplicateResourceException;
import com.voltex.userservice.exception.InvalidRequestException;
import com.voltex.userservice.exception.ResourceNotFoundException;
import com.voltex.userservice.repository.UserRepository;
import com.voltex.userservice.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    // This method represent registering the user data
    @Override
    public UserResponse registerUser(UserRequest request) {

        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email is already registered");
        }

        User user = new User();

        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());

        // if the user email ends with @voltex.com then the user role will set as
        // "ADMIN" else "USER"
        if (request.getEmail().toLowerCase().endsWith("@voltex.com")) {
            user.setRole(UserRole.ADMIN);
        } else {
            user.setRole(UserRole.USER);
        }
        user.setActive(true);

        User savedUser = userRepository.save(user);

        return new UserResponse(
                savedUser.getId(),
                savedUser.getFullName(),
                savedUser.getEmail(),
                savedUser.getPhone(),
                savedUser.getRole(),
                savedUser.isActive(),
                savedUser.getCreatedAt());
    }

    // Retrieve a profile
    @Override
    public UserResponse getProfile(Long userId) {
        User user = userRepository
                .findByIdAndActiveTrue(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Active user not found"));

        return toUserResponse(user);
    }

    // Updating a profile
    @Override
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {

        User user = userRepository
                .findByIdAndActiveTrue(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Active user not found"));

        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone());

        User updatedUser = userRepository.save(user);
        return toUserResponse(updatedUser);
    }

    // Deactivate a profile
    @Override
    public void deactivateAccount(Long userId) {
        User user = userRepository
                .findByIdAndActiveTrue(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Active user not found"));

        user.setActive(false);
        userRepository.save(user);
    }

    // Change the password
    @Override
    public void changePassword(Long userId, ChangePasswordRequest request) {

        User user = userRepository
                .findByIdAndActiveTrue(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Active user not found"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new InvalidRequestException("Current password is incorrect");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));

        userRepository.save(user);
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt());
    }

    // User Login request
    @Override
    public LoginResponse login(LoginRequest request) {

        String email = request.getEmail().trim().toLowerCase();

        User existingUser = userRepository
                .findByEmail(email)
                .filter(userObj -> userObj.isActive())
                .orElseThrow(() -> new InvalidRequestException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), existingUser.getPassword())) {

            throw new InvalidRequestException("Invalid email or password");
        }

        String token = jwtService.generateToken(existingUser.getEmail(), existingUser.getRole());

        return new LoginResponse(
                token, "Bearer", existingUser.getId(), existingUser.getEmail(), existingUser.getRole());
    }
}
