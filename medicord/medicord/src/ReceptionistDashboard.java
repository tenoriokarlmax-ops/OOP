// LAYER: UI | PILLAR: Inheritance (extends DashboardPanel) + Polymorphism (repository interfaces)
import abstraction.ActivityRepository;
import abstraction.AppointmentRepository;
import abstraction.ClinicDayRepository;
import abstraction.PatientRepository;
import abstraction.UserRepository;
import exception.DatabaseException;
import exception.ValidationException;
import model.Appointment;
import model.Patient;
import model.User;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Receptionist: patient list, patient registration, and appointments (book / history / close day). */
public class ReceptionistDashboard extends DashboardPanel {

    private final DefaultTableModel patientModel = Theme.model(
            new String[]{"ID", "Name", "Sex", "Contact", "Registered"},
            new Object[0][]);

    private final DefaultTableModel apptModel = Theme.model(
            new String[]{"Time", "Patient", "Doctor", "Reason", "Status"},
            new Object[0][]);

    private final PatientRepository patients;
    private final AppointmentRepository appointments;
    private final UserRepository users;
    private final ClinicDayRepository clinicDays;
    private final ActivityRepository activity;
    private final String receptionistUsername;

    public ReceptionistDashboard(String username, Runnable onLogout,
                                 PatientRepository patients, AppointmentRepository appointments,
                                 UserRepository users, ClinicDayRepository clinicDays,
                                 ActivityRepository activity) {
        super("Receptionist", username, onLogout);
        this.patients = patients;
        this.appointments = appointments;
        this.users = users;
        this.clinicDays = clinicDays;
        this.activity = activity;
        this.receptionistUsername = username;
        addPage("Patients", patientsPage());
        addPage("Register Patient", registerPage());
        addPage("Appointments", appointmentsPage());
    }

    /** Reloads fresh data every time a page is opened. */
    @Override
    protected void showPage(String title) {
        if ("Patients".equals(title)) {
            refreshPatients();
        } else if ("Appointments".equals(title)) {
            refreshAppointments();
        }
        super.showPage(title);
    }

    // ---------- data refresh ----------
    private void refreshPatients() {
        try {
            List<Patient> all = patients.findAll();
            patientModel.setRowCount(0);
            for (Patient p : all) {
                patientModel.addRow(new Object[]{p.getId(), p.getFullName(), p.getSex(),
                        p.getContactNumber(), Formats.date(p.getRegisteredDate())});
            }
        } catch (DatabaseException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    /** Active (not archived, not inactive) doctors. */
    private List<User> activeDoctors() {
        List<User> result = new ArrayList<>();
        for (User u : users.findAll()) {
            if ("Doctor".equals(u.getRole()) && "Active".equals(u.getStatus()) && !u.isArchived()) {
                result.add(u);
            }
        }
        return result;
    }

    /** Today's active schedule. Once the day is closed the list is empty (records stay in History). */
    private void refreshAppointments() {
        apptModel.setRowCount(0);
        try {
            LocalDate today = LocalDate.now();
            if (clinicDays.isClosed(today)) {
                return;
            }
            for (Appointment a : appointments.findByDate(today)) {
                apptModel.addRow(new Object[]{Formats.time(a.getAppointmentTime()), a.getPatientName(),
                        a.getDoctorName(), a.getReason(), a.getStatus()});
            }
        } catch (DatabaseException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    /** Adds a line to the activity log. A logging problem must never block the action itself. */
    private void log(String action) {
        try {
            activity.log(receptionistUsername, action);
        } catch (DatabaseException ignored) {
            // already written to the console log by the database layer
        }
    }

    // ---------- pages ----------
    private JComponent patientsPage() {
        JTable table = Theme.table(patientModel);
        Theme.HintField search = Theme.searchField("Search patients by name, ID or contact...");
        Theme.attachFilter(table, search);

        Theme.RoundedButton register = new Theme.RoundedButton("+ Register patient");
        register.addActionListener(e -> showPage("Register Patient"));

        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);
        body.add(Theme.toolbar(search, register), BorderLayout.NORTH);
        body.add(Theme.scrollPane(table), BorderLayout.CENTER);

        return Theme.page("Patients", "Find and manage registered patients.", body);
    }

    /** Registering only saves the patient. Booking a visit is done separately on the Appointments page. */
    private JComponent registerPage() {
        JTextField name = Theme.textField();
        JSpinner birth = Theme.dateSpinner();
        JComboBox<String> sex = Theme.comboBox("Female", "Male");
        JTextField contact = Theme.textField();
        JTextField address = Theme.textField();
        JTextField guardian = Theme.textField();

        JPanel grid = new JPanel(new GridLayout(0, 2, 22, 18));
        grid.setOpaque(false);
        grid.add(Theme.labeled("Full name", name));
        grid.add(Theme.labeled("Date of birth", birth));
        grid.add(Theme.labeled("Sex", sex));
        grid.add(Theme.labeled("Contact number", contact));
        grid.add(Theme.labeled("Address", address));
        grid.add(Theme.labeled("Guardian / emergency contact", guardian));

        Theme.RoundedButton save = new Theme.RoundedButton("Save patient");
        Theme.RoundedButton clear = new Theme.RoundedButton("Clear", true);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        buttons.setOpaque(false);
        buttons.add(save);
        buttons.add(clear);

        Theme.RoundedPanel card = Theme.card();
        card.setLayout(new BorderLayout(0, 24));
        card.add(grid, BorderLayout.CENTER);
        card.add(buttons, BorderLayout.SOUTH);

        clear.addActionListener(e -> {
            name.setText("");
            contact.setText("");
            address.setText("");
            guardian.setText("");
        });

        save.addActionListener(e -> {
            if (name.getText().isBlank() || contact.getText().isBlank()) {
                JOptionPane.showMessageDialog(this, "Name and contact number are required.");
                return;
            }
            try {
                LocalDate dob = ((Date) birth.getValue()).toInstant()
                        .atZone(ZoneId.systemDefault()).toLocalDate();
                // id == null -> the repository assigns the next P-XXXX id
                Patient p = new Patient(null, name.getText(), (String) sex.getSelectedItem(), dob,
                        contact.getText(), address.getText(), guardian.getText(), LocalDate.now());
                patients.save(p);
                log("Registered patient " + p.getFullName());
                JOptionPane.showMessageDialog(this, "Patient registered with ID " + p.getId() + ".");
                clear.doClick();
                showPage("Patients");
            } catch (ValidationException | DatabaseException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        });

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(card, BorderLayout.NORTH);

        return Theme.page("Register Patient", "Enter the patient's basic information.", body);
    }

    private JComponent appointmentsPage() {
        JTable table = Theme.table(apptModel);
        Theme.HintField search = Theme.searchField("Search appointments...");
        Theme.attachFilter(table, search);

        Theme.RoundedButton book = new Theme.RoundedButton("+ Book appointment");
        book.addActionListener(e -> bookAppointment());
        Theme.RoundedButton history = new Theme.RoundedButton("History", true);
        history.addActionListener(e -> showHistory());
        Theme.RoundedButton close = new Theme.RoundedButton("Close day", true);
        close.addActionListener(e -> closeDay());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(book);
        actions.add(history);
        actions.add(close);

        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);
        body.add(Theme.toolbar(search, actions), BorderLayout.NORTH);
        body.add(Theme.scrollPane(table), BorderLayout.CENTER);

        return Theme.page("Appointments", "Today's schedule.", body);
    }

    // ---------- actions ----------
    /** Books a visit: the receptionist must choose the patient AND the doctor. */
    private void bookAppointment() {
        try {
            if (clinicDays.isClosed(LocalDate.now())) {
                JOptionPane.showMessageDialog(this, "Today has been closed. No more appointments can be booked.");
                return;
            }
            List<Patient> all = patients.findAll();
            List<User> docs = activeDoctors();
            if (all.isEmpty() || docs.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Register a patient and make sure a doctor is available first.");
                return;
            }
            // Index 0 is a placeholder, so nothing is chosen until the receptionist picks it.
            String[] patientNames = new String[all.size() + 1];
            patientNames[0] = "Select patient";
            for (int i = 0; i < all.size(); i++) {
                patientNames[i + 1] = all.get(i).getId() + " - " + all.get(i).getFullName();
            }
            String[] doctorNames = new String[docs.size() + 1];
            doctorNames[0] = "Select doctor";
            for (int i = 0; i < docs.size(); i++) {
                doctorNames[i + 1] = docs.get(i).getFullName();
            }
            JComboBox<String> patientBox = Theme.comboBox(patientNames);
            JComboBox<String> docBox = Theme.comboBox(doctorNames);
            JTextField reason = Theme.textField();

            JPanel form = Theme.formPanel(
                    new String[]{"Patient", "Doctor", "Reason for visit"},
                    new JComponent[]{patientBox, docBox, reason});
            form.setPreferredSize(new Dimension(360, 280));

            int result = JOptionPane.showConfirmDialog(this, form, "Book appointment",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) {
                return;
            }
            if (patientBox.getSelectedIndex() <= 0) {
                JOptionPane.showMessageDialog(this, "Please choose a patient.");
                return;
            }
            if (docBox.getSelectedIndex() <= 0) {
                JOptionPane.showMessageDialog(this, "Please choose a doctor.");
                return;
            }
            if (reason.getText().isBlank()) {
                JOptionPane.showMessageDialog(this, "Reason for visit is required.");
                return;
            }
            Patient patient = all.get(patientBox.getSelectedIndex() - 1);
            User doctor = docs.get(docBox.getSelectedIndex() - 1);
            appointments.save(new Appointment(0, patient.getId(), doctor.getUsername(), LocalDate.now(),
                    LocalTime.now().withSecond(0).withNano(0), reason.getText(), "Waiting"));
            log("Booked appointment for " + patient.getFullName());
            refreshAppointments();
        } catch (ValidationException | DatabaseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    /** Read-only list of every appointment ever recorded, newest first. */
    private void showHistory() {
        DefaultTableModel model = Theme.model(
                new String[]{"Date", "Time", "Patient", "Doctor", "Reason", "Status"},
                new Object[0][]);
        try {
            List<Appointment> all = appointments.findAll();
            for (int i = all.size() - 1; i >= 0; i--) {
                Appointment a = all.get(i);
                model.addRow(new Object[]{Formats.date(a.getAppointmentDate()),
                        Formats.time(a.getAppointmentTime()), a.getPatientName(),
                        a.getDoctorName(), a.getReason(), a.getStatus()});
            }
        } catch (DatabaseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
            return;
        }
        JScrollPane pane = Theme.scrollPane(Theme.table(model));
        pane.setPreferredSize(new Dimension(780, 360));
        JOptionPane.showMessageDialog(this, pane, "Appointment history", JOptionPane.PLAIN_MESSAGE);
    }

    /** End of day: marks today Closed. Nothing is deleted; the active schedule starts clean. */
    private void closeDay() {
        try {
            LocalDate today = LocalDate.now();
            if (clinicDays.isClosed(today)) {
                JOptionPane.showMessageDialog(this, "Today has already been closed.");
                return;
            }
            int result = JOptionPane.showConfirmDialog(this,
                    "Close today's records? The active schedule will be cleared for the next day.\n"
                    + "All records are kept in History.",
                    "Close day", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result == JOptionPane.OK_OPTION) {
                clinicDays.closeDay(today, receptionistUsername);
                log("Closed the day");
                refreshAppointments();
                JOptionPane.showMessageDialog(this, "Day closed. Records are saved in History.");
            }
        } catch (DatabaseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }
}
