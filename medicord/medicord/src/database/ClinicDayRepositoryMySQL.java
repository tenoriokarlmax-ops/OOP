package database;

import abstraction.ClinicDayRepository;
import exception.DatabaseException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.logging.Level;
import java.util.logging.Logger;

// LAYER: Database (MySQL) - implements the ClinicDayRepository contract
public class ClinicDayRepositoryMySQL implements ClinicDayRepository {

    private static final Logger LOG = Logger.getLogger(ClinicDayRepositoryMySQL.class.getName());

    @Override
    public boolean isClosed(LocalDate date) {
        String sql = "SELECT status FROM clinic_days WHERE day_date = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && "Closed".equals(rs.getString("status"));
            }
        } catch (SQLException e) {
            String msg = "Unable to check the clinic day. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }

    @Override
    public void closeDay(LocalDate date, String closedBy) {
        String sql = "INSERT INTO clinic_days (day_date, status, closed_by, closed_at) "
                   + "VALUES (?, 'Closed', ?, NOW()) "
                   + "ON DUPLICATE KEY UPDATE status = 'Closed', closed_by = ?, closed_at = NOW()";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            ps.setString(2, closedBy);
            ps.setString(3, closedBy);
            ps.executeUpdate();
        } catch (SQLException e) {
            String msg = "Unable to close the day. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }
}
