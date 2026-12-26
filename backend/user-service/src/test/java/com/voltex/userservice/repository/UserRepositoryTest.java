package com.voltex.userservice.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.voltex.userservice.entity.User;
import com.voltex.userservice.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

/**
 * JPA slice test against H2 (MySQL mode). Flyway applies the real migrations and Hibernate validates the
 * entity mapping against them, so schema drift fails here.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private User persist(String email, boolean active) {
        User user = new User();
        user.setFullName("Kevin");
        user.setEmail(email);
        user.setPassword("encoded");
        user.setRole(UserRole.USER);
        user.setActive(active);
        return userRepository.saveAndFlush(user);
    }

    @Test
    void saveSetsIdAndAuditTimestamps() {
        User saved = persist("kevin@gmail.com", true);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void findsByEmailAndChecksExistence() {
        persist("kevin@gmail.com", true);

        assertThat(userRepository.findByEmail("kevin@gmail.com")).isPresent();
        assertThat(userRepository.existsByEmail("kevin@gmail.com")).isTrue();
        assertThat(userRepository.existsByEmail("other@gmail.com")).isFalse();
    }

    @Test
    void findByIdAndActiveTrueIgnoresInactiveUsers() {
        User active = persist("active@gmail.com", true);
        User inactive = persist("inactive@gmail.com", false);

        assertThat(userRepository.findByIdAndActiveTrue(active.getId())).isPresent();
        assertThat(userRepository.findByIdAndActiveTrue(inactive.getId())).isEmpty();
    }
}
