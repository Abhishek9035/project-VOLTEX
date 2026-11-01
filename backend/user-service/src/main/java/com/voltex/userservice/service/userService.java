package com.voltex.userservice.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.voltex.userservice.dto.changePasswordRequest;
import com.voltex.userservice.dto.updateProfileRequest;
import com.voltex.userservice.dto.userRequest;
import com.voltex.userservice.dto.userResponse;
import com.voltex.userservice.entity.user;
import com.voltex.userservice.exception.duplicateResourceException;
import com.voltex.userservice.exception.invalidRequestException;
import com.voltex.userservice.exception.resourceNotFoundException;
import com.voltex.userservice.repository.userRepository;

@Service
public class userService {

	private final userRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public userService(userRepository userRepository, PasswordEncoder passwordEncoder) {

		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	// This method represent registering the user data
	public userResponse registerUser(userRequest request) {

		String email = request.getEmail().trim().toLowerCase();

		if (userRepository.existsByEmail(email)) {
			throw new duplicateResourceException("Email is already registered");
		}

		user user = new user();

		user.setFullName(request.getFullName().trim());
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode(request.getPassword()));
		user.setPhone(request.getPhone());
		user.setRole("USER");
		user.setActive(true);

		user savedUser = userRepository.save(user);

		return new userResponse(savedUser.getId(), savedUser.getFullName(), savedUser.getEmail(), savedUser.getPhone(),
				savedUser.getRole(), savedUser.isActive(), savedUser.getCreatedAt());
	}

	// Retrieve a profile
	public userResponse getProfile(Long userId) {
		user user = userRepository.findByIdAndActiveTrue(userId)
				.orElseThrow(() -> new resourceNotFoundException("Active user not found"));

		return toUserResponse(user);
	}

	// Updating a profile
	public userResponse updateProfile(Long userId, updateProfileRequest request) {

		user user = userRepository.findByIdAndActiveTrue(userId)
				.orElseThrow(() -> new resourceNotFoundException("Active user not found"));

		user.setFullName(request.getFullName().trim());
		user.setPhone(request.getPhone());

		user updatedUser = userRepository.save(user);
		return toUserResponse(updatedUser);
	}

	// Deactivate a profile
	public void deactivateAccount(Long userId) {
		user user = userRepository.findByIdAndActiveTrue(userId)
				.orElseThrow(() -> new resourceNotFoundException("Active user not found"));

		user.setActive(false);
		userRepository.save(user);
	}

	// Change the password
	public void changePassword(Long userId, changePasswordRequest request) {

		user user = userRepository.findByIdAndActiveTrue(userId)
				.orElseThrow(() -> new resourceNotFoundException("Active user not found"));

		if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
			throw new invalidRequestException("Current password is incorrect");
		}

		user.setPassword(passwordEncoder.encode(request.getNewPassword()));

		userRepository.save(user);
	}

	private userResponse toUserResponse(user user) {
		return new userResponse(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(), user.getRole(),
				user.isActive(), user.getCreatedAt());
	}
}
