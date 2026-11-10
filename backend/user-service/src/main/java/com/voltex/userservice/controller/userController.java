package com.voltex.userservice.controller;

import org.apache.tomcat.util.net.openssl.ciphers.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.voltex.userservice.dto.LoginRequest;
import com.voltex.userservice.dto.LoginResponse;
import com.voltex.userservice.dto.UserResponse;
import com.voltex.userservice.dto.changePasswordRequest;
import com.voltex.userservice.dto.updateProfileRequest;
import com.voltex.userservice.dto.userRequest;
import com.voltex.userservice.entity.User;
import com.voltex.userservice.exception.ResourceNotFoundException;
import com.voltex.userservice.repository.UserRepository;
import com.voltex.userservice.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("api/users")
public class UserController {

	private final UserService userService;

	public UserController(UserService userService) {
		this.userService = userService;
		
	}

	// create and save the data of the user
	@PostMapping("/register")
	public ResponseEntity<UserResponse> registerUser(@Valid @RequestBody userRequest request) {

		UserResponse response = userService.registerUser(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	// Retrieve user profile
	@GetMapping("/{userId}")
	public ResponseEntity<UserResponse> getProfile(@PathVariable("userId") Long userId) {

		UserResponse response = userService.getProfile(userId);

		return ResponseEntity.ok(response);
	}

	// Update user profile
	@PutMapping("/{userId}")
	public ResponseEntity<UserResponse> updateProfile(@PathVariable("userId") Long userId,
			@Valid @RequestBody updateProfileRequest request) {

		UserResponse response = userService.updateProfile(userId, request);

		return ResponseEntity.ok(response);
	}

	// Deactivate user account
	@DeleteMapping("/{userId}")
	public ResponseEntity<Void> deactivateAccount(@PathVariable("userId") Long userId) {

		userService.deactivateAccount(userId);

		return ResponseEntity.noContent().build();
	}

	// Change password
	@PutMapping("/{userId}/change-password")
	public ResponseEntity<String> changePassword(@PathVariable("userId") Long userId,
			@Valid @RequestBody changePasswordRequest request) {

		userService.changePassword(userId, request);

		return ResponseEntity.ok("Password changed successfully");
	}

	// User Account management login request
	@PostMapping("/login")
	public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {

		LoginResponse response = userService.login(request);

		return ResponseEntity.ok(response);
	}

}
