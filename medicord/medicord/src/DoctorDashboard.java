// LAYER: UI | PILLAR: Inheritance (extends DashboardPanel) + Polymorphism (repository interfaces)
import abstraction.ActivityRepository;
import abstraction.AppointmentRepository;
import abstraction.ClinicDayRepository;
import abstraction.ConsultationRepository;
import exception.DatabaseException;
import exception.ValidationException;
import model.Appointment;
import model.Consultation;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Doctor: today's queue, consultation form, and patient records (history). */
public class DoctorDashboard extends DashboardPanel {

    private static final long serialVersionUID = 1L;

	private final DefaultTableModel recordModel = Theme.model(
            new String[]{"Date", "Patient", "Diagnosis", "Prescription"},
            new Object[0][]);

    private final DefaultTableModel queueModel = Theme.model(
            new String[]{"Time", "Patient", "Reason", "Status"},
            new Object[0][]);

    private final AppointmentRepository appointments;
    private final ConsultationRepository consultations;
    private final ClinicDayRepository clinicDays;
    private final ActivityRepository activity;
    private final String doctorUsername;

    /** Today's patients still to be seen (everything except "Done"); empty once the day is closed. */
    private final List<Appointment> queue = new ArrayList<>();

    private JComboBox<String> patientBox;   // built in consultationPage()

    public DoctorDashboard(String username, Runnable onLogout,
                           AppointmentRepository appointments, ConsultationRepository consultations,
                           ClinicDayRepository clinicDays, ActivityRepository activity) {
        super("Doctor", username, onLogout);
        this.appointments = appointments;
        this.consultations = consultations;
        this.clinicDays = clinicDays;
        this.activity = activity;
        this.doctorUsername = username;
        addPage("Today's Queue", queuePage());
        addPage("Consultation", consultationPage());
        addPage("Patient Records", recordsPage());
    }

    /** Reloads fresh data every time a page is opened, so newly registered patients always show up. */
    @Override
    protected void showPage(String title) {
        if ("Today's Queue".equals(title) || "Consultation".equals(title)) {
            refreshQueue();
        } else if ("Patient Records".equals(title)) {
            refreshRecords();
        }
        super.showPage(title);
    }

    /** Adds a line to the activity log. A logging problem must never block the action itself. */
    private void log(String action) {
        try {
            activity.log(doctorUsername, action);
        } catch (DatabaseException ignored) {
            // already written to the console log by the database layer
        }
    }

    // ---------- data refresh ----------
    private void refreshQueue() {
        queue.clear();
        queueModel.setRowCount(0);
        try {
            LocalDate today = LocalDate.now();
            if (!clinicDays.isClosed(today)) {
                for (Appointment a : appointments.findByDate(today)) {
                    if (!"Done".equals(a.getStatus())) {
                        queue.add(a);
                    }
                }
            }
        } catch (DatabaseException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
        for (Appointment a : queue) {
            queueModel.addRow(new Object[]{Formats.time(a.getAppointmentTime()), a.getPatientName(),
                    a.getReason(), a.getStatus()});
        }
        if (patientBox != null) {
            String[] names = new String[queue.size()];
            for (int i = 0; i < names.length; i++) {
                names[i] = queue.get(i).getPatientName();
            }
            patientBox.setModel(new DefaultComboBoxModel<>(names));
        }
    }

    /** Reloads Patient Records from the repository (newest on top, all past days included). */
    private void refreshRecords() {
        try {
            List<Consultation> all = consultations.findAll();
            recordModel.setRowCount(0);
            for (Consultation c : all) {
                recordModel.addRow(new Object[]{Formats.date(c.getConsultationDate()), c.getPatientName(),
                        c.getDiagnosis(), c.getPrescription()});
            }
        } catch (DatabaseException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    // ---------- pages ----------
    private JComponent queuePage() {
        JPanel stats = new JPanel(new GridLayout(1, 3, 18, 0));
        stats.setOpaque(false);
        stats.add(Theme.statBox("Waiting", "4", "patients"));
        stats.add(Theme.statBox("Seen today", "9", "patients"));
        stats.add(Theme.statBox("Next", "10:00", "Juan Dela Cruz"));

        JTable table = Theme.table(queueModel);

        Theme.RoundedButton close = new Theme.RoundedButton("Close day", true);
        close.addActionListener(e -> closeDay());
        JPanel filler = new JPanel();
        filler.setOpaque(false);

        JPanel top = new JPanel(new BorderLayout(0, 18));
        top.setOpaque(false);
        top.add(Theme.toolbar(filler, close), BorderLayout.NORTH);
        top.add(stats, BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(0, 24));
        body.setOpaque(false);
        body.add(top, BorderLayout.NORTH);
        body.add(Theme.scrollPane(table), BorderLayout.CENTER);

        return Theme.page("Today's Queue", "Patients assigned to you today.", body);
    }

    private JComponent consultationPage() {
        patientBox = Theme.comboBox();
        JScrollPane diagnosis = Theme.textArea(4);
        JScrollPane prescription = Theme.textArea(4);

        JPanel form = Theme.stack();
        form.add(Theme.labeled("Patient", patientBox));
        form.add(Box.createVerticalStrut(16));
        form.add(Theme.labeled("Diagnosis / notes", diagnosis));
        form.add(Box.createVerticalStrut(16));
        form.add(Theme.labeled("Prescription", prescription));
        form.add(Box.createVerticalStrut(20));

        Theme.RoundedButton save = new Theme.RoundedButton("Save consultation");
        form.add(Theme.left(save));

        save.addActionListener(e -> {
            JTextArea d = (JTextArea) diagnosis.getViewport().getView();
            JTextArea p = (JTextArea) prescription.getViewport().getView();
            if (d.getText().isBlank()) {
                JOptionPane.showMessageDialog(this, "Please enter a diagnosis or notes.");
                return;
            }
            int idx = patientBox.getSelectedIndex();
            if (idx < 0 || idx >= queue.size()) {
                JOptionPane.showMessageDialog(this, "No patient is waiting in today's queue.");
                return;
            }
            try {
                Appointment visit = queue.get(idx);
                Consultation c = new Consultation(0, visit.getPatientId(), doctorUsername,
                        LocalDate.now(), d.getText(), p.getText());
                consultations.save(c);
                visit.setStatus("Done");          // the patient has been seen: leaves the queue
                appointments.update(visit);
                log("Saved consultation for " + visit.getPatientName());
                d.setText("");
                p.setText("");
                JOptionPane.showMessageDialog(this, "Consultation saved.");
                showPage("Patient Records");
            } catch (ValidationException | DatabaseException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        });

        Theme.RoundedPanel card = Theme.card();
        card.setLayout(new BorderLayout());
        card.add(form, BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(card, BorderLayout.NORTH);

        return Theme.page("Consultation", "Record diagnosis and prescription.", body);
    }

    private JComponent recordsPage() {
        JTable table = Theme.table(recordModel);
        Theme.HintField search = Theme.searchField("Search records...");
        Theme.attachFilter(table, search);

        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);
        body.add(Theme.toolbar(search, null), BorderLayout.NORTH);
        body.add(Theme.scrollPane(table), BorderLayout.CENTER);

        return Theme.page("Patient Records", "Past consultations and prescriptions.", body);
    }

    // ---------- actions ----------
    /** End of day: same clinic-wide close as the receptionist's. Nothing is deleted. */
    private void closeDay() {
        try {
            LocalDate today = LocalDate.now();
            if (clinicDays.isClosed(today)) {
                JOptionPane.showMessageDialog(this, "Today has already been closed.");
                return;
            }
            int result = JOptionPane.showConfirmDialog(this,
                    "Close today's records? The queue will be cleared for the next day.\n"
                    + "All records are kept in Patient Records.",
                    "Close day", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result == JOptionPane.OK_OPTION) {
                clinicDays.closeDay(today, doctorUsername);
                log("Closed the day");
                refreshQueue();
                JOptionPane.showMessageDialog(this, "Day closed. Records are saved.");
            }
        } catch (DatabaseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }
}
