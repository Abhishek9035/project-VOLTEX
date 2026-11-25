package com.voltex.userservice.service;

import com.voltex.userservice.dto.*;
import com.voltex.userservice.entity.User;
import com.voltex.userservice.enums.UserRole;
import com.voltex.userservice.repository.UserRepository;
import com.voltex.userservice.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserServiceImpl userServiceImpl;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Test
    public void userRoleRegisterTest() {
        UserRequest request = new UserRequest();
        request.setFullName("Joe Marco");
        request.setPhone("8984783421");
        request.setPassword("joemarco@123");
        request.setEmail("joemarco@gmail.com");
        when(userRepository.existsByEmail("joemarco@gmail.com")).thenReturn(false);
        when(passwordEncoder.encode("joemarco@123")).thenReturn("encoded");

        User user = new User();
        user.setId(1L);
        user.setFullName("Joe Marco");
        user.setPassword("encoded");
        user.setPhone("8984783421");
        user.setEmail("joemarco@gmail.com");
        user.setRole(UserRole.USER);
        user.setActive(true);

        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponse response = userServiceImpl.registerUser(request);
        assertEquals(1L, response.getId());
        assertEquals("Joe Marco", response.getFullName());
        assertEquals("joemarco@gmail.com", response.getEmail());
        assertEquals("8984783421", response.getPhone());
        assertEquals(UserRole.USER, response.getRole());
        assertTrue(response.isActive());

    }

    @Test
    public void adminRegisterTest() {
        UserRequest request = new UserRequest();
        request.setFullName("Joesph");
        request.setPhone("8984783445");
        request.setPassword("joesph@123");
        request.setEmail("joesph@voltex.com");
        when(userRepository.existsByEmail("joesph@voltex.com")).thenReturn(false);
        when(passwordEncoder.encode("joesph@123")).thenReturn("encoded");

        User user = new User();
        user.setId(2L);
        user.setFullName("Joesph");
        user.setPassword("encoded");
        user.setPhone("8984783445");
        user.setEmail("joesph@voltex.com");
        if (user.getEmail().endsWith("@voltex.com")) {
            user.setRole(UserRole.ADMIN);
        } else {
            user.setRole(UserRole.USER);
        }
        user.setActive(true);

        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponse response = userServiceImpl.registerUser(request);
        assertEquals(2L, response.getId());
        assertEquals("Joesph", response.getFullName());
        assertEquals("joesph@voltex.com", response.getEmail());
        assertEquals("8984783445", response.getPhone());
        assertEquals(UserRole.ADMIN, response.getRole());
        assertTrue(response.isActive());
    }

    @Test
    public void getUserDetails() {

        User user = new User();
        user.setId(1L);
        user.setFullName("Joe");
        user.setEmail("joe@gmail.com");
        user.setPhone("8987903422");
        user.setPassword("joe@123");
        user.setRole(UserRole.USER);
        user.setActive(true);

        when(userRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(user));
        UserResponse response = userServiceImpl.getProfile(1L);
        assertEquals(1L, response.getId());
        assertEquals("Joe", response.getFullName());
        assertEquals("joe@gmail.com", response.getEmail());
        assertEquals("8987903422", response.getPhone());
        assertEquals(UserRole.USER, response.getRole());
        assertTrue(response.isActive());
    }

    @Test
    public void updateUserProfile() {
        User user = new User();
        user.setId(1L);
        user.setFullName("Kevin");
        user.setEmail("kevin@gmail.com");
        user.setPassword("kevin@123");
        user.setPhone("9089908978");
        user.setRole(UserRole.USER);
        user.setActive(true);

        UpdateProfileRequest request = new UpdateProfileRequest();
        request.setFullName("Kevin Joe");
        request.setPhone("9089908979");

        when(userRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponse response = userServiceImpl.updateProfile(1L, request);

        assertEquals("Kevin Joe", response.getFullName());
        assertEquals("9089908979", response.getPhone());

    }

    @Test
    public void userDeactivateRequest() {
        User user = new User();
        user.setId(1L);
        user.setFullName("Kevin");
        user.setEmail("kevin@gmail.com");
        user.setPassword("kevin@123");
        user.setPhone("9089908978");
        user.setRole(UserRole.USER);
        user.setActive(true);

        when(userRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        userServiceImpl.deactivateAccount(1L);
        if (user.isActive()) {
            throw new AssertionError("User should be Inactive");
        }
    }

    @Test
    public void changePasswordRequest() {
        User user = new User();
        user.setId(1L);
        user.setFullName("Kevin");
        user.setEmail("kevin@gmail.com");
        user.setPassword("oldEncodedPassword");
        user.setPhone("9089908978");
        user.setRole(UserRole.USER);
        user.setActive(true);

        ChangePasswordRequest passwordRequest = new ChangePasswordRequest();
        passwordRequest.setCurrentPassword("kevin@123");
        passwordRequest.setNewPassword("kevin@9035");

        when(userRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("kevin@123", "oldEncodedPassword"))
                .thenReturn(true);

        when(passwordEncoder.encode("kevin@9035")).thenReturn("newEncodedPassword");
        userServiceImpl.changePassword(1L, passwordRequest);
        assertEquals("newEncodedPassword", user.getPassword());
    }

    @Test
    public void userLoginRequest() {
        LoginRequest request = new LoginRequest();
        request.setEmail("kevin@gmail.com");
        request.setPassword("kevin@123");

        User user = new User();
        user.setId(1L);
        user.setEmail("kevin@gmail.com");
        user.setPassword("EncodedPassword");
        user.setRole(UserRole.USER);
        user.setActive(true);

        when(userRepository.findByEmail("kevin@gmail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("kevin@123", "EncodedPassword"))
                .thenReturn(true);

        when(jwtService.generateToken("kevin@gmail.com",UserRole.USER)).thenReturn("dummy-jwt-token");

        LoginResponse response = userServiceImpl.login(request);

        assertEquals("dummy-jwt-token", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(1L, response.getUserId());
        assertEquals("kevin@gmail.com", response.getEmail());
        assertEquals(UserRole.USER, response.getRole());

    }

}
