package database;

import abstraction.UserRepository;
import exception.DatabaseException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import model.User;

// LAYER: Database (MySQL) - implements the UserRepository contract
public class UserRepositoryMySQL implements UserRepository {

    private static final Logger LOG = Logger.getLogger(UserRepositoryMySQL.class.getName());

    private static final String SELECT =
            "SELECT username, full_name, password_hash, role, status, is_archived FROM users";

    @Override
    public List<User> findAll() {
        List<User> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT + " ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            String msg = "Unable to load staff accounts. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }

    @Override
    public User findByUsername(String username) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT + " WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null; // null = "no such user", never an error
            }
        } catch (SQLException e) {
            String msg = "Unable to look up the user. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }

    @Override
    public void save(User user) {
        String sql = "INSERT INTO users (username, full_name, password_hash, role, status, is_archived) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getFullName());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getRole());
            ps.setString(5, user.getStatus());
            ps.setBoolean(6, user.isArchived());
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Failed to save user " + user.getUsername(), e);
            if ("23000".equals(e.getSQLState())) {
                throw new DatabaseException("That username is already taken.", e);
            }
            throw new DatabaseException("Unable to save the user. Please check the database connection.", e);
        }
    }

    @Override
    public void update(User user) {
        String sql = "UPDATE users SET full_name = ?, role = ?, status = ? WHERE username = ?";
        int rows;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getRole());
            ps.setString(3, user.getStatus());
            ps.setString(4, user.getUsername());
            rows = ps.executeUpdate();
        } catch (SQLException e) {
            String msg = "Unable to update the user. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
        if (rows == 0) {
            throw new DatabaseException("User not found: " + user.getUsername());
        }
    }

    @Override
    public void archive(String username) {
        // Soft delete only - there is intentionally no DELETE statement anywhere.
        String sql = "UPDATE users SET is_archived = 1 WHERE username = ?";
        int rows;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            rows = ps.executeUpdate();
        } catch (SQLException e) {
            String msg = "Unable to archive the user. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
        if (rows == 0) {
            throw new DatabaseException("User not found: " + username);
        }
    }

    private static User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setFullName(rs.getString("full_name"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setRole(rs.getString("role"));
        u.setStatus(rs.getString("status"));
        u.setArchived(rs.getBoolean("is_archived"));
        return u;
    }
}
