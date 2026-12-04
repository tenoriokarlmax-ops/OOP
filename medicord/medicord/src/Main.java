// LAYER: UI entry point + composition root (the only place that names the concrete MySQL classes)
import abstraction.ActivityRepository;
import abstraction.AppointmentRepository;
import abstraction.AuthService;
import abstraction.ClinicDayRepository;
import abstraction.ConsultationRepository;
import abstraction.PatientRepository;
import abstraction.StatsRepository;
import abstraction.UserRepository;
import database.ActivityRepositoryMySQL;
import database.AppointmentRepositoryMySQL;
import database.ClinicDayRepositoryMySQL;
import database.ConsultationRepositoryMySQL;
import database.DBConnection;
import database.PatientRepositoryMySQL;
import database.StatsRepositoryMySQL;
import database.UserRepositoryMySQL;
import exception.DatabaseException;
import service.AuthServiceImpl;

import javax.swing.*;
import java.awt.*;

/**
 * Application entry point. Owns the window and switches between
 * the login screen and the role-specific dashboards.
 */
public class Main extends JFrame {

    // Everything below is typed by its INTERFACE (polymorphism); only the right-hand side is MySQL.
    private final UserRepository userRepo = new UserRepositoryMySQL();
    private final PatientRepository patientRepo = new PatientRepositoryMySQL();
    private final AppointmentRepository appointmentRepo = new AppointmentRepositoryMySQL();
    private final ConsultationRepository consultationRepo = new ConsultationRepositoryMySQL();
    private final ClinicDayRepository clinicDayRepo = new ClinicDayRepositoryMySQL();
    private final StatsRepository statsRepo = new StatsRepositoryMySQL();
    private final ActivityRepository activityRepo = new ActivityRepositoryMySQL();
    private final AuthService authService = new AuthServiceImpl(userRepo);

    public Main() {
        super("MediCord | Government Health Center");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1320, 820);
        setMinimumSize(new Dimension(1080, 700));
        setLocationRelativeTo(null);
        showLogin();
    }

    /** Shows a fresh login screen (also used after logout). */
    public void showLogin() {
        show(new LoginFrame(authService, this::showDashboard));
    }

    /** Opens the dashboard that matches the logged-in role. */
    public void showDashboard(String role, String username) {
        Runnable logout = this::showLogin;
        JComponent dashboard;
        switch (role) {
            case "Admin":        dashboard = new AdminDashboard(username, logout, userRepo, statsRepo, activityRepo); break;
            case "Receptionist": dashboard = new ReceptionistDashboard(username, logout, patientRepo, appointmentRepo, userRepo, clinicDayRepo, activityRepo); break;
            case "Doctor":       dashboard = new DoctorDashboard(username, logout, appointmentRepo, consultationRepo, clinicDayRepo, activityRepo); break;
            default: throw new IllegalArgumentException("Unknown role: " + role);
        }
        show(dashboard);
    }

    private void show(JComponent view) {
        getContentPane().removeAll();
        getContentPane().add(view, BorderLayout.CENTER);
        getContentPane().revalidate();
        getContentPane().repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            Main window = new Main();
            window.setVisible(true);
            try {
                DBConnection.testConnection();
            } catch (DatabaseException e) {
                JOptionPane.showMessageDialog(window,
                        "Cannot connect to the MySQL database. Please check that MySQL is running "
                        + "and that db.properties is correct.");
                System.exit(1);
            }
        });
    }
}
