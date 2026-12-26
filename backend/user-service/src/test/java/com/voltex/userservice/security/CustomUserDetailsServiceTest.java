package com.voltex.userservice.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.voltex.userservice.entity.User;
import com.voltex.userservice.enums.UserRole;
import com.voltex.userservice.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    private static User user(boolean active) {
        User user = new User();
        user.setId(7L);
        user.setEmail("admin@voltex.com");
        user.setPassword("encoded");
        user.setRole(UserRole.ADMIN);
        user.setActive(active);
        return user;
    }

    @Test
    void loadsActiveUserWithRoleAuthority() {
        when(userRepository.findByEmail("admin@voltex.com")).thenReturn(Optional.of(user(true)));

        UserDetails details = userDetailsService.loadUserByUsername("admin@voltex.com");

        assertThat(details.getUsername()).isEqualTo("admin@voltex.com");
        assertThat(details.getPassword()).isEqualTo("encoded");
        assertThat(details.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
        assertThat(details).isInstanceOfSatisfying(AuthenticatedUser.class, principal -> {
            assertThat(principal.getId()).isEqualTo(7L);
            assertThat(principal.isAdmin()).isTrue();
        });
    }

    @Test
    void rejectsInactiveUser() {
        when(userRepository.findByEmail("admin@voltex.com")).thenReturn(Optional.of(user(false)));

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("admin@voltex.com"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void rejectsUnknownUser() {
        when(userRepository.findByEmail("ghost@voltex.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("ghost@voltex.com"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
