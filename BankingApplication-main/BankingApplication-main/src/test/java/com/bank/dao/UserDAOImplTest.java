package com.bank.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class UserDAOImplTest {

    private JdbcTemplate jdbc;
    private UserDAOImpl userDAO;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        var dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("CREATE TABLE users ("
                + "user_id INT AUTO_INCREMENT PRIMARY KEY, "
                + "username VARCHAR(100) NOT NULL UNIQUE, "
                + "email VARCHAR(150) NOT NULL UNIQUE, "
                + "password VARCHAR(255) NOT NULL, "
                + "role VARCHAR(20) NOT NULL)");
        userDAO = new UserDAOImpl(jdbc);
    }

    @Test
    void loginUpgradesLegacyPlaintextPasswordAndNeverReturnsStoredPassword() {
        jdbc.update("INSERT INTO users(username, email, password, role) VALUES(?,?,?,?)",
                "alice", "alice@example.test", "legacy-pass", "CUSTOMER");

        var user = userDAO.login("alice", "legacy-pass");

        assertNotNull(user);
        assertEquals("alice", user.getUsername());
        assertNull(user.getPassword());
        String storedPassword = jdbc.queryForObject(
                "SELECT password FROM users WHERE username=?", String.class, "alice");
        assertNotEquals("legacy-pass", storedPassword);
        assertTrue(passwordEncoder.matches("legacy-pass", storedPassword));
        assertNull(userDAO.login("alice", "wrong-pass"));
    }

    @Test
    void createUserStoresOnlyBcryptHash() {
        int userId = userDAO.createUser("bob", "bob@example.test", "secure-pass", "CUSTOMER");

        assertTrue(userId > 0);
        String storedPassword = jdbc.queryForObject(
                "SELECT password FROM users WHERE user_id=?", String.class, userId);
        assertNotEquals("secure-pass", storedPassword);
        assertTrue(passwordEncoder.matches("secure-pass", storedPassword));
        assertNotNull(userDAO.login("bob", "secure-pass"));
    }

    @Test
    void passwordChangeVerifiesCurrentPasswordAndStoresNewHash() {
        jdbc.update("INSERT INTO users(username, email, password, role) VALUES(?,?,?,?)",
                "carol", "carol@example.test", "old-pass", "CUSTOMER");
        int userId = jdbc.queryForObject(
                "SELECT user_id FROM users WHERE username=?", Integer.class, "carol");

        assertFalse(userDAO.changePassword(userId, "incorrect", "new-secure-pass"));
        assertTrue(userDAO.changePassword(userId, "old-pass", "new-secure-pass"));
        assertNull(userDAO.login("carol", "old-pass"));
        assertNotNull(userDAO.login("carol", "new-secure-pass"));
    }
}
