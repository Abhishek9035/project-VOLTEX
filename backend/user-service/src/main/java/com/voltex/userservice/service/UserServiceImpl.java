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
import com.voltex.userservice.exception.TooManyRequestsException;
import com.voltex.userservice.repository.UserRepository;
import com.voltex.userservice.security.JwtService;
import com.voltex.userservice.security.LoginAttemptService;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;

    // Hash compared against when the email is unknown, so that login takes the same time either way.
    private volatile String dummyPasswordHash;

    public UserServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            LoginAttemptService loginAttemptService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.loginAttemptService = loginAttemptService;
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

        // Self-registration always creates a USER. Grant ADMIN in the database, never from user input.
        user.setRole(UserRole.USER);
        user.setActive(true);

        User savedUser;
        try {
            savedUser = userRepository.save(user);
        } catch (DataIntegrityViolationException ex) {
            // Two registrations with the same email at the same time: the unique key rejects the second one.
            throw new DuplicateResourceException("Email is already registered");
        }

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
        // Tokens issued before this time stop working.
        user.setPasswordChangedAt(LocalDateTime.now(ZoneOffset.UTC));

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

        if (loginAttemptService.isBlocked(email)) {
            throw new TooManyRequestsException("Too many failed login attempts. Try again later.");
        }

        Optional<User> existingUser = userRepository.findByEmail(email).filter(User::isActive);

        // Always run one password check, also for an unknown or inactive email, so the response time does not
        // tell whether the account exists.
        String passwordHash = existingUser.map(User::getPassword).orElseGet(this::dummyPasswordHash);
        boolean passwordMatches = passwordEncoder.matches(request.getPassword(), passwordHash);

        if (existingUser.isEmpty() || !passwordMatches) {
            loginAttemptService.loginFailed(email);
            throw new InvalidRequestException("Invalid email or password");
        }

        loginAttemptService.loginSucceeded(email);
        User user = existingUser.get();
        String token = jwtService.generateToken(user.getEmail(), user.getRole());

        return new LoginResponse(token, "Bearer", user.getId(), user.getEmail(), user.getRole());
    }

    private String dummyPasswordHash() {
        String hash = dummyPasswordHash;
        if (hash == null) {
            hash = passwordEncoder.encode("voltex-dummy-password-for-timing");
            dummyPasswordHash = hash;
        }
        return hash;
    }
}
