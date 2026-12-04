package database;

import abstraction.PatientRepository;
import exception.DatabaseException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import model.Patient;

// LAYER: Database (MySQL) - implements the PatientRepository contract
public class PatientRepositoryMySQL implements PatientRepository {

    private static final Logger LOG = Logger.getLogger(PatientRepositoryMySQL.class.getName());

    private static final String SELECT =
            "SELECT id, full_name, sex, birth_date, contact_number, address, guardian, registered_date FROM patients";

    @Override
    public List<Patient> findAll() {
        List<Patient> list = new ArrayList<>();
        String sql = SELECT + " ORDER BY CAST(SUBSTRING(id, 3) AS UNSIGNED)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            String msg = "Unable to load patients. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }

    @Override
    public Patient findById(String id) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT + " WHERE id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null; // null = "no such patient", never an error
            }
        } catch (SQLException e) {
            String msg = "Unable to look up the patient. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }

    @Override
    public void save(Patient p) {
        String insert = "INSERT INTO patients (id, full_name, sex, birth_date, contact_number, address, guardian, registered_date) "
                      + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection()) {
            if (p.getId() == null) {
                p.setId(nextId(c));
            }
            try (PreparedStatement ps = c.prepareStatement(insert)) {
                ps.setString(1, p.getId());
                ps.setString(2, p.getFullName());
                ps.setString(3, p.getSex());
                ps.setDate(4, Date.valueOf(p.getBirthDate()));
                ps.setString(5, p.getContactNumber());
                ps.setString(6, p.getAddress());
                ps.setString(7, p.getGuardian());
                ps.setDate(8, Date.valueOf(p.getRegisteredDate()));
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            String msg = "Unable to save the patient. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }

    @Override
    public void update(Patient p) {
        String sql = "UPDATE patients SET full_name = ?, sex = ?, birth_date = ?, contact_number = ?, "
                   + "address = ?, guardian = ? WHERE id = ?";
        int rows;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getFullName());
            ps.setString(2, p.getSex());
            ps.setDate(3, Date.valueOf(p.getBirthDate()));
            ps.setString(4, p.getContactNumber());
            ps.setString(5, p.getAddress());
            ps.setString(6, p.getGuardian());
            ps.setString(7, p.getId());
            rows = ps.executeUpdate();
        } catch (SQLException e) {
            String msg = "Unable to update the patient. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
        if (rows == 0) {
            throw new DatabaseException("Patient not found: " + p.getId());
        }
    }

    /** Next "P-XXXX" id, continuing after the highest existing one (first id is P-1021). */
    private static String nextId(Connection c) throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(id, 3) AS UNSIGNED)), 1020) + 1 FROM patients";
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return "P-" + rs.getLong(1);
        }
    }

    private static Patient map(ResultSet rs) throws SQLException {
        Patient p = new Patient();
        p.setId(rs.getString("id"));
        p.setFullName(rs.getString("full_name"));
        p.setSex(rs.getString("sex"));
        p.setBirthDate(rs.getDate("birth_date").toLocalDate());
        p.setContactNumber(rs.getString("contact_number"));
        p.setAddress(rs.getString("address"));
        p.setGuardian(rs.getString("guardian"));
        p.setRegisteredDate(rs.getDate("registered_date").toLocalDate());
        return p;
    }
}
