package com.voltex.userservice.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

	@PostMapping("/register") // create and save the data of the user
	public ResponseEntity<userResponse> registerUser(@Valid @RequestBody userRequest request) {

		userResponse response = userService.registerUser(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}
	
	

}
