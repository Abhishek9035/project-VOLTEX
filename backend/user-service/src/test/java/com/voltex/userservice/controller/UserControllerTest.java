package com.voltex.userservice.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.voltex.userservice.dto.LoginResponse;
import com.voltex.userservice.dto.UserResponse;
import com.voltex.userservice.enums.UserRole;
import com.voltex.userservice.exception.DuplicateResourceException;
import com.voltex.userservice.exception.ResourceNotFoundException;
import com.voltex.userservice.exception.TooManyRequestsException;
import com.voltex.userservice.security.AuthenticatedUser;
import com.voltex.userservice.security.JwtService;
import com.voltex.userservice.security.SecurityConfig;
import com.voltex.userservice.service.UserService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import java.time.Instant;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Web slice test: controller, validation, exception handler, security filter chain and JWT filter, without
 * a database. Authentication runs through the real {@code JwtAuthenticationFilter} with a mocked
 * {@link JwtService}.
 */
@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    private static final String TOKEN = "valid-token";
    private static final String EMAIL = "kevin@gmail.com";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    private static final String BEARER = "Bearer " + TOKEN;

    // Token for the given user, issued now. The real JwtAuthenticationFilter loads the user and checks it.
    private void authenticateAs(AuthenticatedUser user) {
        authenticateAs(user, Instant.now());
    }

    private void authenticateAs(AuthenticatedUser user, Instant issuedAt) {
        when(jwtService.extractAllClaims(TOKEN))
                .thenReturn(Jwts.claims()
                        .subject(user.getUsername())
                        .issuedAt(Date.from(issuedAt))
                        .build());
        when(userDetailsService.loadUserByUsername(user.getUsername())).thenReturn(user);
    }

    private static AuthenticatedUser user(Long id) {
        return new AuthenticatedUser(id, EMAIL, "x", UserRole.USER, null);
    }

    private static AuthenticatedUser admin() {
        return new AuthenticatedUser(99L, "admin@voltex.com", "x", UserRole.ADMIN, null);
    }

    private static UserResponse kevin() {
        return new UserResponse(1L, "Kevin", EMAIL, "9089908978", UserRole.USER, true, null);
    }

    @Test
    void registerIsPublicAndReturns201() throws Exception {
        when(userService.registerUser(any())).thenReturn(kevin());

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
				{"fullName":"Kevin","email":"kevin@gmail.com","password":"kevin@123","phone":"9089908978"}
				"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void registerRejectsInvalidPayloadWithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
				{"fullName":"","email":"not-an-email","password":"short"}
				"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fullName").exists())
                .andExpect(jsonPath("$.email").value("Enter a valid email address"))
                .andExpect(jsonPath("$.password").exists());

        verifyNoInteractions(userService);
    }

    @Test
    void registerDuplicateEmailReturns409() throws Exception {
        when(userService.registerUser(any())).thenThrow(new DuplicateResourceException("Email is already registered"));

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
				{"fullName":"Kevin","email":"kevin@gmail.com","password":"kevin@123"}
				"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Email is already registered"));
    }

    @Test
    void loginIsPublicAndReturnsToken() throws Exception {
        when(userService.login(any())).thenReturn(new LoginResponse("jwt", "Bearer", 1L, EMAIL, UserRole.USER));

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
				{"email":"kevin@gmail.com","password":"kevin@123"}
				"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("jwt"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void protectedEndpointWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/users/1")).andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    @Test
    void protectedEndpointWithInvalidTokenReturns401() throws Exception {
        when(jwtService.extractAllClaims("bad-token")).thenThrow(new MalformedJwtException("bad"));

        mockMvc.perform(get("/api/users/1").header(HttpHeaders.AUTHORIZATION, "Bearer bad-token"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    @Test
    void getProfileWithValidTokenReturns200() throws Exception {
        authenticateAs(user(1L));
        when(userService.getProfile(1L)).thenReturn(kevin());

        mockMvc.perform(get("/api/users/1").header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Kevin"));
    }

    @Test
    void getProfileForMissingUserReturns404() throws Exception {
        authenticateAs(admin());
        when(userService.getProfile(42L)).thenThrow(new ResourceNotFoundException("Active user not found"));

        mockMvc.perform(get("/api/users/42").header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Active user not found"));
    }

    @Test
    void deactivateReturns204() throws Exception {
        authenticateAs(user(1L));

        mockMvc.perform(delete("/api/users/1").header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(status().isNoContent());

        verify(userService).deactivateAccount(eq(1L));
    }

    // --- access control ---

    @Test
    void userCannotReadAnotherUsersProfile() throws Exception {
        authenticateAs(user(1L));

        mockMvc.perform(get("/api/users/2").header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(userService);
    }

    @Test
    void userCannotUpdateOrDeactivateAnotherUser() throws Exception {
        authenticateAs(user(1L));

        mockMvc.perform(put("/api/users/2")
                        .header(HttpHeaders.AUTHORIZATION, BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
				{"fullName":"Mallory"}
				"""))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/users/2").header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(status().isForbidden());

        verifyNoInteractions(userService);
    }

    @Test
    void adminCanReadAnyProfile() throws Exception {
        authenticateAs(admin());
        when(userService.getProfile(1L)).thenReturn(kevin());

        mockMvc.perform(get("/api/users/1").header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(status().isOk());
    }

    @Test
    void adminCannotChangeAnotherUsersPassword() throws Exception {
        authenticateAs(admin());

        mockMvc.perform(put("/api/users/1/change-password")
                        .header(HttpHeaders.AUTHORIZATION, BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
				{"currentPassword":"kevin@123","newPassword":"kevin@9035"}
				"""))
                .andExpect(status().isForbidden());

        verify(userService, never()).changePassword(any(), any());
    }

    @Test
    void userCanChangeOwnPassword() throws Exception {
        authenticateAs(user(1L));

        mockMvc.perform(put("/api/users/1/change-password")
                        .header(HttpHeaders.AUTHORIZATION, BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
				{"currentPassword":"kevin@123","newPassword":"kevin@9035"}
				"""))
                .andExpect(status().isOk());

        verify(userService).changePassword(eq(1L), any());
    }

    // --- token checks in the filter ---

    @Test
    void tokenIssuedBeforePasswordChangeIsRejected() throws Exception {
        Instant changedAt = Instant.now();
        authenticateAs(new AuthenticatedUser(1L, EMAIL, "x", UserRole.USER, changedAt), changedAt.minusSeconds(60));

        mockMvc.perform(get("/api/users/1").header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    @Test
    void tokenOfDeactivatedUserReturns401() throws Exception {
        when(jwtService.extractAllClaims(TOKEN))
                .thenReturn(Jwts.claims().subject(EMAIL).issuedAt(new Date()).build());
        when(userDetailsService.loadUserByUsername(EMAIL)).thenThrow(new UsernameNotFoundException("inactive"));

        mockMvc.perform(get("/api/users/1").header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(status().isUnauthorized());
    }

    // --- error mapping ---

    @Test
    void lockedLoginReturns429() throws Exception {
        when(userService.login(any())).thenThrow(new TooManyRequestsException("Too many failed login attempts."));

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
				{"email":"kevin@gmail.com","password":"kevin@123"}
				"""))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is missing or malformed"));
    }

    @Test
    void nonNumericUserIdReturns400() throws Exception {
        authenticateAs(user(1L));

        mockMvc.perform(get("/api/users/abc").header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unsupportedMethodReturns405() throws Exception {
        authenticateAs(user(1L));

        mockMvc.perform(patch("/api/users/1").header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists(HttpHeaders.ALLOW));
    }
}
