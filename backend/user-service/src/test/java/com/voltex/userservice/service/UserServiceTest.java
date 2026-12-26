package com.voltex.userservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Pure unit tests for {@link UserServiceImpl}: no Spring context, collaborators mocked.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private LoginAttemptService loginAttemptService;

    @InjectMocks
    private UserServiceImpl userService;

    @Captor
    private ArgumentCaptor<User> userCaptor;

    private static User activeUser(Long id, String email, String encodedPassword) {
        User user = new User();
        user.setId(id);
        user.setFullName("Kevin");
        user.setEmail(email);
        user.setPassword(encodedPassword);
        user.setPhone("9089908978");
        user.setRole(UserRole.USER);
        user.setActive(true);
        return user;
    }

    private static UserRequest registerRequest(String fullName, String email, String password) {
        UserRequest request = new UserRequest();
        request.setFullName(fullName);
        request.setEmail(email);
        request.setPassword(password);
        request.setPhone("8984783421");
        return request;
    }

    // --- registerUser ---

    // Self-registration never grants ADMIN, whatever the email domain.
    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"joemarco@gmail.com, USER", "joesph@voltex.com, USER", "Joesph@VOLTEX.com, USER"})
    void registerUser_alwaysAssignsUserRole(String email, UserRole expectedRole) {
        when(userRepository.existsByEmail(email.toLowerCase())).thenReturn(false);
        when(passwordEncoder.encode("secret@123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        UserResponse response = userService.registerUser(registerRequest("  Joe Marco  ", email, "secret@123"));

        verify(userRepository).save(userCaptor.capture());
        User persisted = userCaptor.getValue();
        assertThat(persisted.getRole()).isEqualTo(expectedRole);
        assertThat(persisted.getEmail()).isEqualTo(email.toLowerCase());
        assertThat(persisted.getFullName()).isEqualTo("Joe Marco");
        assertThat(persisted.getPassword()).isEqualTo("encoded");
        assertThat(persisted.isActive()).isTrue();

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getRole()).isEqualTo(expectedRole);
        assertThat(response.getPhone()).isEqualTo("8984783421");
        assertThat(response.isActive()).isTrue();
    }

    @Test
    void registerUser_rejectsDuplicateEmail() {
        when(userRepository.existsByEmail("joe@gmail.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.registerUser(registerRequest("Joe", " Joe@Gmail.com ", "secret@123")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Email is already registered");

        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void registerUser_concurrentDuplicateBecomesConflict() {
        when(userRepository.existsByEmail("joe@gmail.com")).thenReturn(false);
        when(passwordEncoder.encode("secret@123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenThrow(new DataIntegrityViolationException("uk_users_email"));

        assertThatThrownBy(() -> userService.registerUser(registerRequest("Joe", "joe@gmail.com", "secret@123")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Email is already registered");
    }

    // --- getProfile ---

    @Test
    void getProfile_returnsActiveUser() {
        when(userRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(activeUser(1L, "joe@gmail.com", "x")));

        UserResponse response = userService.getProfile(1L);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEmail()).isEqualTo("joe@gmail.com");
        assertThat(response.getRole()).isEqualTo(UserRole.USER);
        assertThat(response.isActive()).isTrue();
    }

    @Test
    void getProfile_throwsWhenUserMissingOrInactive() {
        when(userRepository.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getProfile(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Active user not found");
    }

    // --- updateProfile ---

    @Test
    void updateProfile_updatesNameAndPhone() {
        User user = activeUser(1L, "kevin@gmail.com", "x");
        when(userRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        UpdateProfileRequest request = new UpdateProfileRequest();
        request.setFullName("  Kevin Joe ");
        request.setPhone("9089908979");

        UserResponse response = userService.updateProfile(1L, request);

        assertThat(response.getFullName()).isEqualTo("Kevin Joe");
        assertThat(response.getPhone()).isEqualTo("9089908979");
    }

    @Test
    void updateProfile_throwsWhenUserMissing() {
        when(userRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateProfile(1L, new UpdateProfileRequest()))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(userRepository, never()).save(any());
    }

    // --- deactivateAccount ---

    @Test
    void deactivateAccount_marksUserInactive() {
        User user = activeUser(1L, "kevin@gmail.com", "x");
        when(userRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(user));

        userService.deactivateAccount(1L);

        verify(userRepository).save(user);
        assertThat(user.isActive()).isFalse();
    }

    // --- changePassword ---

    @Test
    void changePassword_encodesAndStoresNewPassword() {
        User user = activeUser(1L, "kevin@gmail.com", "oldEncoded");
        when(userRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("kevin@123", "oldEncoded")).thenReturn(true);
        when(passwordEncoder.encode("kevin@9035")).thenReturn("newEncoded");

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("kevin@123");
        request.setNewPassword("kevin@9035");
        userService.changePassword(1L, request);

        verify(userRepository).save(user);
        assertThat(user.getPassword()).isEqualTo("newEncoded");
        assertThat(user.getPasswordChangedAt())
                .isCloseTo(LocalDateTime.now(ZoneOffset.UTC), within(5, ChronoUnit.SECONDS));
    }

    @Test
    void changePassword_rejectsWrongCurrentPassword() {
        User user = activeUser(1L, "kevin@gmail.com", "oldEncoded");
        when(userRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "oldEncoded")).thenReturn(false);

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("wrong");
        request.setNewPassword("kevin@9035");

        assertThatThrownBy(() -> userService.changePassword(1L, request))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Current password is incorrect");
        assertThat(user.getPassword()).isEqualTo("oldEncoded");
        verify(userRepository, never()).save(any());
    }

    // --- login ---

    @Test
    void login_returnsBearerTokenForValidCredentials() {
        User user = activeUser(1L, "kevin@gmail.com", "encoded");
        when(userRepository.findByEmail("kevin@gmail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("kevin@123", "encoded")).thenReturn(true);
        when(jwtService.generateToken("kevin@gmail.com", UserRole.USER)).thenReturn("jwt-token");

        LoginResponse response = userService.login(loginRequest(" Kevin@Gmail.com ", "kevin@123"));

        assertThat(response.getAccessToken()).isEqualTo("jwt-token");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getEmail()).isEqualTo("kevin@gmail.com");
        assertThat(response.getRole()).isEqualTo(UserRole.USER);
        verify(loginAttemptService).loginSucceeded("kevin@gmail.com");
    }

    @Test
    void login_rejectsWrongPassword() {
        User user = activeUser(1L, "kevin@gmail.com", "encoded");
        when(userRepository.findByEmail("kevin@gmail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("bad", "encoded")).thenReturn(false);

        assertThatThrownBy(() -> userService.login(loginRequest("kevin@gmail.com", "bad")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Invalid email or password");
        verify(jwtService, never()).generateToken(any(), any());
        verify(loginAttemptService).loginFailed("kevin@gmail.com");
    }

    // Unknown and inactive accounts still run one password check, so timing does not reveal them.
    @Test
    void login_rejectsInactiveUserAfterDummyPasswordCheck() {
        User user = activeUser(1L, "kevin@gmail.com", "encoded");
        user.setActive(false);
        when(userRepository.findByEmail("kevin@gmail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode(anyString())).thenReturn("dummyHash");

        assertThatThrownBy(() -> userService.login(loginRequest("kevin@gmail.com", "kevin@123")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Invalid email or password");
        verify(passwordEncoder).matches("kevin@123", "dummyHash");
        verify(passwordEncoder, never()).matches(any(), eq("encoded"));
        verify(loginAttemptService).loginFailed("kevin@gmail.com");
    }

    @Test
    void login_rejectsUnknownEmailAfterDummyPasswordCheck() {
        when(userRepository.findByEmail("nobody@gmail.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.login(loginRequest("nobody@gmail.com", "x")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Invalid email or password");
        verify(passwordEncoder).matches(eq("x"), isNull());
        verify(loginAttemptService).loginFailed("nobody@gmail.com");
    }

    @Test
    void login_rejectsLockedEmailWithoutCheckingPassword() {
        when(loginAttemptService.isBlocked("kevin@gmail.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.login(loginRequest("Kevin@gmail.com", "kevin@123")))
                .isInstanceOf(TooManyRequestsException.class);
        verify(userRepository, never()).findByEmail(any());
        verify(passwordEncoder, never()).matches(any(), any());
    }

    private static LoginRequest loginRequest(String email, String password) {
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }
}
