package database;

import abstraction.ActivityRepository;
import exception.DatabaseException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import model.Activity;

// LAYER: Database (MySQL) - implements the ActivityRepository contract
public class ActivityRepositoryMySQL implements ActivityRepository {

    private static final Logger LOG = Logger.getLogger(ActivityRepositoryMySQL.class.getName());

    @Override
    public void log(String username, String action) {
        String sql = "INSERT INTO activity_log (username, action) VALUES (?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, action);
            ps.executeUpdate();
        } catch (SQLException e) {
            String msg = "Unable to write to the activity log.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }

    @Override
    public List<Activity> findRecent(int limit) {
        String sql = "SELECT id, username, action, created_at FROM activity_log "
                   + "ORDER BY created_at DESC, id DESC LIMIT ?";
        List<Activity> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Activity a = new Activity();
                    a.setId(rs.getInt("id"));
                    a.setUsername(rs.getString("username"));
                    a.setAction(rs.getString("action"));
                    a.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    list.add(a);
                }
            }
            return list;
        } catch (SQLException e) {
            String msg = "Unable to load recent activity. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }
}
