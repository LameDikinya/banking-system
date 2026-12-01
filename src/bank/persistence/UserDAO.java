package bank.persistence;

import bank.model.Customer;
import bank.model.Role;
import bank.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/** Data access for logins. Only the salted password hash is stored, never the password. */
public class UserDAO {

    public void insert(Connection c, User user) throws SQLException {
        String sql = "INSERT INTO users (username, password_salt, password_hash, role, customer_id) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setBytes(2, user.getSalt());
            ps.setBytes(3, user.getPasswordHash());
            ps.setString(4, user.getRole().name());
            ps.setString(5, user.getCustomer() == null ? null : user.getCustomer().getCustomerId());
            ps.executeUpdate();
        }
    }

    /** ownerLookup turns a stored customer ID into a Customer object. */
    public Optional<User> findByUsername(Connection c, String username,
                                         Function<String, Customer> ownerLookup) throws SQLException {
        String sql = "SELECT username, password_salt, password_hash, role, customer_id FROM users WHERE username = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(read(rs, ownerLookup)) : Optional.empty();
            }
        }
    }

    public List<User> findAll(Connection c, Function<String, Customer> ownerLookup) throws SQLException {
        String sql = "SELECT username, password_salt, password_hash, role, customer_id FROM users ORDER BY username";
        List<User> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(read(rs, ownerLookup));
            }
        }
        return list;
    }

    /** Replaces the stored salt and hash (for example after a password change). */
    public boolean update(Connection c, User user) throws SQLException {
        String sql = "UPDATE users SET password_salt = ?, password_hash = ? WHERE username = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBytes(1, user.getSalt());
            ps.setBytes(2, user.getPasswordHash());
            ps.setString(3, user.getUsername());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(Connection c, String username) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE username = ?")) {
            ps.setString(1, username);
            return ps.executeUpdate() > 0;
        }
    }

    public int count(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM users"); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static User read(ResultSet rs, Function<String, Customer> ownerLookup) throws SQLException {
        String customerId = rs.getString("customer_id");
        return new User(rs.getString("username"), rs.getBytes("password_salt"), rs.getBytes("password_hash"),
                Role.valueOf(rs.getString("role")), customerId == null ? null : ownerLookup.apply(customerId));
    }
}
