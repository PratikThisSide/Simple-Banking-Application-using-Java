package com.bank.dao;

import java.sql.PreparedStatement;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;

import com.bank.entity.User;

@Repository
public class UserDAOImpl implements UserDAO {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserDAOImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<User> USER_MAPPER = (rs, rowNum) -> {
        User u = new User();
        u.setUserId(rs.getInt("user_id"));
        u.setUsername(rs.getString("username"));
        u.setPassword(rs.getString("password"));
        u.setRole(rs.getString("role"));
        return u;
    };

    @Override
    public User login(String username, String password) {
        String sql = "SELECT * FROM users WHERE username=?";
        List<User> list = jdbc.query(sql, USER_MAPPER, username);
        if (list.isEmpty()) {
            return null;
        }

        User user = list.get(0);
        String storedPassword = user.getPassword();
        if (!passwordMatches(password, storedPassword)) {
            return null;
        }

        if (!isBcryptHash(storedPassword)) {
            String upgradedHash = passwordEncoder.encode(password);
            jdbc.update("UPDATE users SET password=? WHERE user_id=? AND password=?",
                    upgradedHash, user.getUserId(), storedPassword);
        }

        user.setPassword(null);
        return user;
    }

    @Override
    public int createUser(String username, String email, String password, String role) {
        String sql = "INSERT INTO users(username, email, password, role) VALUES(?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, new String[]{"user_id"});
            ps.setString(1, username);
            ps.setString(2, email);
            ps.setString(3, passwordEncoder.encode(password));
            ps.setString(4, role);
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key != null ? key.intValue() : -1;
    }

    @Override
    public boolean changePassword(int userId, String oldPassword, String newPassword) {
        List<String> storedPasswords = jdbc.query(
                "SELECT password FROM users WHERE user_id=?",
                (rs, rowNum) -> rs.getString("password"), userId);
        if (storedPasswords.isEmpty() || !passwordMatches(oldPassword, storedPasswords.get(0))) {
            return false;
        }

        String sql = "UPDATE users SET password=? WHERE user_id=? AND password=?";
        return jdbc.update(sql, passwordEncoder.encode(newPassword), userId, storedPasswords.get(0)) > 0;
    }

    private boolean passwordMatches(String rawPassword, String storedPassword) {
        if (rawPassword == null || storedPassword == null) {
            return false;
        }
        return isBcryptHash(storedPassword)
                ? passwordEncoder.matches(rawPassword, storedPassword)
                : rawPassword.equals(storedPassword);
    }

    private boolean isBcryptHash(String password) {
        return password != null && (password.startsWith("$2a$")
                || password.startsWith("$2b$")
                || password.startsWith("$2y$"));
    }
}
