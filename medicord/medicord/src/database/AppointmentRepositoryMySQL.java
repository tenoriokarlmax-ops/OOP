package database;

import abstraction.AppointmentRepository;
import exception.DatabaseException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import model.Appointment;

// LAYER: Database (MySQL) - implements the AppointmentRepository contract
public class AppointmentRepositoryMySQL implements AppointmentRepository {

    private static final Logger LOG = Logger.getLogger(AppointmentRepositoryMySQL.class.getName());

    private static final String SELECT =
            "SELECT a.id, a.patient_id, p.full_name AS patient_name, a.doctor_username, "
          + "u.full_name AS doctor_name, a.appt_date, a.appt_time, a.reason, a.status "
          + "FROM appointments a "
          + "JOIN patients p ON p.id = a.patient_id "
          + "JOIN users u ON u.username = a.doctor_username ";
    private static final String ORDER = " ORDER BY a.appt_date, a.appt_time, a.id";

    @Override
    public List<Appointment> findAll() {
        return query(SELECT + ORDER, null, null);
    }

    @Override
    public List<Appointment> findByDate(LocalDate date) {
        return query(SELECT + "WHERE a.appt_date = ?" + ORDER, Date.valueOf(date), null);
    }

    @Override
    public List<Appointment> findByDoctor(String doctorUsername) {
        return query(SELECT + "WHERE a.doctor_username = ?" + ORDER, null, doctorUsername);
    }

    @Override
    public void save(Appointment a) {
        String sql = "INSERT INTO appointments (patient_id, doctor_username, appt_date, appt_time, reason, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, a.getPatientId());
            ps.setString(2, a.getDoctorUsername());
            ps.setDate(3, Date.valueOf(a.getAppointmentDate()));
            ps.setTime(4, Time.valueOf(a.getAppointmentTime()));
            ps.setString(5, a.getReason());
            ps.setString(6, a.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    a.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            String msg = "Unable to save the appointment. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }

    @Override
    public void update(Appointment a) {
        String sql = "UPDATE appointments SET patient_id = ?, doctor_username = ?, appt_date = ?, "
                   + "appt_time = ?, reason = ?, status = ? WHERE id = ?";
        int rows;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, a.getPatientId());
            ps.setString(2, a.getDoctorUsername());
            ps.setDate(3, Date.valueOf(a.getAppointmentDate()));
            ps.setTime(4, Time.valueOf(a.getAppointmentTime()));
            ps.setString(5, a.getReason());
            ps.setString(6, a.getStatus());
            ps.setInt(7, a.getId());
            rows = ps.executeUpdate();
        } catch (SQLException e) {
            String msg = "Unable to update the appointment. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
        if (rows == 0) {
            throw new DatabaseException("Appointment not found: " + a.getId());
        }
    }

    /** Runs a SELECT with at most one parameter (a date OR a text value). */
    private List<Appointment> query(String sql, Date dateParam, String textParam) {
        List<Appointment> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (dateParam != null) {
                ps.setDate(1, dateParam);
            } else if (textParam != null) {
                ps.setString(1, textParam);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            String msg = "Unable to load appointments. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }

    private static Appointment map(ResultSet rs) throws SQLException {
        Appointment a = new Appointment();
        a.setId(rs.getInt("id"));
        a.setPatientId(rs.getString("patient_id"));
        a.setPatientName(rs.getString("patient_name"));
        a.setDoctorUsername(rs.getString("doctor_username"));
        a.setDoctorName(rs.getString("doctor_name"));
        a.setAppointmentDate(rs.getDate("appt_date").toLocalDate());
        a.setAppointmentTime(rs.getTime("appt_time").toLocalTime());
        a.setReason(rs.getString("reason"));
        a.setStatus(rs.getString("status"));
        return a;
    }
}
