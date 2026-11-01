package com.voltex.userservice.controller;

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

import com.voltex.userservice.dto.changePasswordRequest;
import com.voltex.userservice.dto.updateProfileRequest;
import com.voltex.userservice.dto.userRequest;
import com.voltex.userservice.dto.userResponse;
import com.voltex.userservice.service.userService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("api/users")
public class userController {

	private final userService userService;

	public userController(userService userService) {
		this.userService = userService;
	}

	// create and save the data of the user
	@PostMapping("/register")
	public ResponseEntity<userResponse> registerUser(@Valid @RequestBody userRequest request) {

		userResponse response = userService.registerUser(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	// Retrieve user profile
	@GetMapping("/{userId}")
	public ResponseEntity<userResponse> getProfile(@PathVariable("userId") Long userId) {

		userResponse response = userService.getProfile(userId);

		return ResponseEntity.ok(response);
	}

	// Update user profile
	@PutMapping("/{userId}")
	public ResponseEntity<userResponse> updateProfile(@PathVariable("userId") Long userId,
			@Valid @RequestBody updateProfileRequest request) {

		userResponse response = userService.updateProfile(userId, request);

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

}
