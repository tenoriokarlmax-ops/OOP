package database;

import abstraction.ConsultationRepository;
import exception.DatabaseException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import model.Consultation;

// LAYER: Database (MySQL) - implements the ConsultationRepository contract
public class ConsultationRepositoryMySQL implements ConsultationRepository {

    private static final Logger LOG = Logger.getLogger(ConsultationRepositoryMySQL.class.getName());

    private static final String SELECT =
            "SELECT k.id, k.patient_id, p.full_name AS patient_name, k.doctor_username, "
          + "k.consult_date, k.diagnosis, k.prescription "
          + "FROM consultations k JOIN patients p ON p.id = k.patient_id ";
    private static final String ORDER = " ORDER BY k.consult_date DESC, k.id DESC"; // newest on top

    @Override
    public List<Consultation> findAll() {
        return query(SELECT + ORDER, null);
    }

    @Override
    public List<Consultation> findByPatient(String patientId) {
        return query(SELECT + "WHERE k.patient_id = ?" + ORDER, patientId);
    }

    @Override
    public void save(Consultation k) {
        String sql = "INSERT INTO consultations (patient_id, doctor_username, consult_date, diagnosis, prescription) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, k.getPatientId());
            ps.setString(2, k.getDoctorUsername());
            ps.setDate(3, Date.valueOf(k.getConsultationDate()));
            ps.setString(4, k.getDiagnosis());
            ps.setString(5, k.getPrescription());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    k.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            String msg = "Unable to save the consultation. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }

    @Override
    public void update(Consultation k) {
        String sql = "UPDATE consultations SET patient_id = ?, doctor_username = ?, consult_date = ?, "
                   + "diagnosis = ?, prescription = ? WHERE id = ?";
        int rows;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, k.getPatientId());
            ps.setString(2, k.getDoctorUsername());
            ps.setDate(3, Date.valueOf(k.getConsultationDate()));
            ps.setString(4, k.getDiagnosis());
            ps.setString(5, k.getPrescription());
            ps.setInt(6, k.getId());
            rows = ps.executeUpdate();
        } catch (SQLException e) {
            String msg = "Unable to update the consultation. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
        if (rows == 0) {
            throw new DatabaseException("Consultation not found: " + k.getId());
        }
    }

    private List<Consultation> query(String sql, String patientId) {
        List<Consultation> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (patientId != null) {
                ps.setString(1, patientId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            String msg = "Unable to load consultations. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }

    private static Consultation map(ResultSet rs) throws SQLException {
        Consultation k = new Consultation();
        k.setId(rs.getInt("id"));
        k.setPatientId(rs.getString("patient_id"));
        k.setPatientName(rs.getString("patient_name"));
        k.setDoctorUsername(rs.getString("doctor_username"));
        k.setConsultationDate(rs.getDate("consult_date").toLocalDate());
        k.setDiagnosis(rs.getString("diagnosis"));
        k.setPrescription(rs.getString("prescription"));
        return k;
    }
}
