package database;

import abstraction.StatsRepository;
import exception.DatabaseException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.logging.Level;
import java.util.logging.Logger;

// LAYER: Database (MySQL) - implements the StatsRepository contract
public class StatsRepositoryMySQL implements StatsRepository {

    private static final Logger LOG = Logger.getLogger(StatsRepositoryMySQL.class.getName());

    @Override
    public int countPatients() {
        return count("SELECT COUNT(*) FROM patients", null);
    }

    @Override
    public int countVisitsOn(LocalDate date) {
        return count("SELECT COUNT(*) FROM appointments WHERE appt_date = ?", Date.valueOf(date));
    }

    @Override
    public int countActiveDoctors() {
        return count("SELECT COUNT(*) FROM users WHERE role = 'Doctor' AND status = 'Active' AND is_archived = 0", null);
    }

    @Override
    public int countActiveStaff() {
        return count("SELECT COUNT(*) FROM users WHERE is_archived = 0", null);
    }

    private int count(String sql, Date param) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (param != null) {
                ps.setDate(1, param);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            String msg = "Unable to load the overview numbers. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }
}
