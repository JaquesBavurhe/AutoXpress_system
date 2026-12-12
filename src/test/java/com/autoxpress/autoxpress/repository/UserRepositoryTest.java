package com.autoxpress.autoxpress.repository;

import com.autoxpress.autoxpress.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Every test is rolled back, so no test users are left in your database.
@SpringBootTest
@Transactional
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private String newUsername() {
        return "test-" + System.nanoTime();
    }

    private int userIdOf(String username) {
        return jdbc.queryForObject(
                "SELECT user_id FROM users WHERE username = ?", Integer.class, username);
    }

    private String hashOf(String username) {
        return jdbc.queryForObject(
                "SELECT password_hash FROM users WHERE username = ?", String.class, username);
    }

    // ================= Logging in =================

    @Test
    void correctPasswordLogsIn() {
        String username = newUsername();
        userRepository.createUser(username, "secret123", "Test User", "Attendant");

        User user = userRepository.login(username, "secret123");

        assertThat(user).isNotNull();
        assertThat(user.getUsername()).isEqualTo(username);
        assertThat(user.getFullName()).isEqualTo("Test User");
        assertThat(user.getRole()).isEqualTo("Attendant");
    }

    @Test
    void wrongPasswordIsRefused() {
        String username = newUsername();
        userRepository.createUser(username, "secret123", "Test User", "Attendant");

        assertThat(userRepository.login(username, "wrong-password")).isNull();
    }

    @Test
    void unknownUsernameIsRefused() {
        assertThat(userRepository.login("nobody-" + System.nanoTime(), "secret123")).isNull();
    }

    @Test
    void deactivatedUserCannotLogInUntilReactivated() {
        String username = newUsername();
        userRepository.createUser(username, "secret123", "Test User", "Attendant");
        int id = userIdOf(username);

        userRepository.setActive(id, false);
        assertThat(userRepository.login(username, "secret123")).isNull();

        userRepository.setActive(id, true);
        assertThat(userRepository.login(username, "secret123")).isNotNull();
    }

    // ================= Passwords =================

    @Test
    void passwordIsStoredAsABCryptHashNotPlainText() {
        String username = newUsername();
        userRepository.createUser(username, "secret123", "Test User", "Attendant");

        String stored = hashOf(username);

        assertThat(stored).isNotEqualTo("secret123");
        assertThat(stored).startsWith("$2");        // BCrypt hashes start with $2a$, $2b$ or $2y$
        assertThat(stored).hasSize(60);
    }

    @Test
    void samePasswordGivesDifferentHashesBecauseOfTheSalt() {
        String first = newUsername();
        String second = newUsername() + "b";
        userRepository.createUser(first, "secret123", "Test One", "Attendant");
        userRepository.createUser(second, "secret123", "Test Two", "Attendant");

        assertThat(hashOf(first)).isNotEqualTo(hashOf(second));
    }

    @Test
    void resetPasswordReplacesTheOldOne() {
        String username = newUsername();
        userRepository.createUser(username, "oldpass1", "Test User", "Attendant");

        userRepository.resetPassword(userIdOf(username), "newpass1");

        assertThat(userRepository.login(username, "oldpass1")).isNull();
        assertThat(userRepository.login(username, "newpass1")).isNotNull();
    }

    // ================= Accounts =================

    @Test
    void duplicateUsernameIsRejected() {
        String username = newUsername();
        userRepository.createUser(username, "secret123", "Test User", "Attendant");

        assertThrows(DuplicateKeyException.class, () ->
                userRepository.createUser(username, "another123", "Someone Else", "Attendant"));
    }

    @Test
    void userListShowsActiveAndInactiveStatus() {
        String username = newUsername();
        userRepository.createUser(username, "secret123", "Status Tester", "Attendant");

        Map<String, Object> active = userRepository.findAll().stream()
                .filter(u -> username.equals(u.get("username")))
                .findFirst().orElseThrow();
        assertThat(active.get("status")).isEqualTo("Active");

        userRepository.setActive(userIdOf(username), false);

        Map<String, Object> inactive = userRepository.findAll().stream()
                .filter(u -> username.equals(u.get("username")))
                .findFirst().orElseThrow();
        assertThat(inactive.get("status")).isEqualTo("Inactive");
    }
}