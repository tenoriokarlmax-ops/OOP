// LAYER: UI | PILLAR: Inheritance (extends DashboardPanel) + Polymorphism (repository interfaces)
import abstraction.ActivityRepository;
import abstraction.StatsRepository;
import abstraction.UserRepository;
import exception.DatabaseException;
import exception.ValidationException;
import model.Activity;
import model.User;
import service.PasswordHasher;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/** Admin: live overview, staff accounts, and reports. */
public class AdminDashboard extends DashboardPanel {

    private final DefaultTableModel userModel = Theme.model(
            new String[]{"Full name", "Username", "Role", "Status"},
            new Object[0][]);

    private final DefaultTableModel activityModel = Theme.model(
            new String[]{"Time", "User", "Action"},
            new Object[0][]);

    private final UserRepository users;
    private final StatsRepository stats;
    private final ActivityRepository activity;
    private final String currentUsername;

    private JPanel statsPanel;   // built in overviewPage(), refilled by refreshOverview()

    public AdminDashboard(String username, Runnable onLogout, UserRepository users,
                          StatsRepository stats, ActivityRepository activity) {
        super("Admin", username, onLogout);
        this.users = users;
        this.stats = stats;
        this.activity = activity;
        this.currentUsername = username;
        addPage("Overview", overviewPage());
        addPage("Staff Accounts", usersPage());
        addPage("Reports", reportsPage());
    }

    /** Reloads fresh data every time a page is opened. */
    @Override
    protected void showPage(String title) {
        if ("Overview".equals(title)) {
            refreshOverview();
        } else if ("Staff Accounts".equals(title)) {
            refreshUsers();
        }
        super.showPage(title);
    }

    // ---------- data refresh ----------
    /** Reloads the Staff Accounts table from the repository (archived users show "Archived"). */
    private void refreshUsers() {
        try {
            List<User> all = users.findAll();
            userModel.setRowCount(0);
            for (User u : all) {
                userModel.addRow(new Object[]{u.getFullName(), u.getUsername(), u.getRole(), u.getDisplayStatus()});
            }
        } catch (DatabaseException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    /** Refills the four stat boxes and the activity table from the database. */
    private void refreshOverview() {
        if (statsPanel == null) {
            return;
        }
        try {
            String patientCount = String.format("%,d", stats.countPatients());
            String visitCount = String.format("%,d", stats.countVisitsOn(LocalDate.now()));
            String doctorCount = String.format("%,d", stats.countActiveDoctors());
            String staffCount = String.format("%,d", stats.countActiveStaff());

            statsPanel.removeAll();
            statsPanel.add(Theme.statBox("Patients", patientCount, "registered"));
            statsPanel.add(Theme.statBox("Today", visitCount, "visits"));
            statsPanel.add(Theme.statBox("Doctors", doctorCount, "on duty"));
            statsPanel.add(Theme.statBox("Staff", staffCount, "accounts"));
            statsPanel.revalidate();
            statsPanel.repaint();

            activityModel.setRowCount(0);
            LocalDate today = LocalDate.now();
            for (Activity a : activity.findRecent(10)) {
                String when = a.getCreatedAt().toLocalDate().equals(today)
                        ? Formats.time(a.getCreatedAt().toLocalTime())
                        : Formats.date(a.getCreatedAt().toLocalDate()) + " " + Formats.time(a.getCreatedAt().toLocalTime());
                activityModel.addRow(new Object[]{when, a.getUsername(), a.getAction()});
            }
        } catch (DatabaseException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    /** Adds a line to the activity log. A logging problem must never block the action itself. */
    private void log(String action) {
        try {
            activity.log(currentUsername, action);
        } catch (DatabaseException ignored) {
            // already written to the console log by the database layer
        }
    }

    // ---------- pages ----------
    private JComponent overviewPage() {
        statsPanel = new JPanel(new GridLayout(1, 4, 18, 0));
        statsPanel.setOpaque(false);

        JTable table = Theme.table(activityModel);

        JPanel body = new JPanel(new BorderLayout(0, 24));
        body.setOpaque(false);
        body.add(statsPanel, BorderLayout.NORTH);
        body.add(Theme.scrollPane(table), BorderLayout.CENTER);

        return Theme.page("Overview", "Recent activity across the health center.", body);
    }

    private JComponent usersPage() {
        JTable table = Theme.table(userModel);
        Theme.HintField search = Theme.searchField("Search staff...");
        Theme.attachFilter(table, search);

        Theme.RoundedButton add = new Theme.RoundedButton("+ Add user");
        add.addActionListener(e -> addUser());

        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);
        body.add(Theme.toolbar(search, add), BorderLayout.NORTH);
        body.add(Theme.scrollPane(table), BorderLayout.CENTER);

        return Theme.page("Staff Accounts", "Manage who can access MediCord.", body);
    }

    private void addUser() {
        JTextField name = Theme.textField();
        JTextField uname = Theme.textField();
        JComboBox<String> role = Theme.comboBox("Admin", "Receptionist", "Doctor");

        JPanel form = Theme.formPanel(
                new String[]{"Full name", "Username", "Role"},
                new JComponent[]{name, uname, role});
        form.setPreferredSize(new Dimension(360, 280));

        int result = JOptionPane.showConfirmDialog(this, form, "Add user",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            if (name.getText().isBlank() || uname.getText().isBlank()) {
                JOptionPane.showMessageDialog(this, "Name and username are required.");
                return;
            }
            try {
                // New accounts get the default initial password (the form has no password field).
                User user = new User(name.getText(), uname.getText(), PasswordHasher.defaultPasswordHash(),
                        (String) role.getSelectedItem(), "Active", false);
                users.save(user);
                log("Created staff account " + user.getUsername());
                refreshUsers();
            } catch (ValidationException | DatabaseException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        }
    }

    /**
     * ARCHIVE FLOW (RULE 6) - soft delete, Admin only.
     * Not wired to any control yet. It uses the same JOptionPane.showConfirmDialog pattern as "Add user".
     * To expose it, call archiveUser("<username>") from an Admin-only action.
     */
    public void archiveUser(String targetUsername) {
        if (targetUsername == null || targetUsername.isBlank()) {
            return;
        }
        if (targetUsername.equalsIgnoreCase(currentUsername)) {
            JOptionPane.showMessageDialog(this, "You cannot archive your own account.");
            return;
        }
        int result = JOptionPane.showConfirmDialog(this,
                "Archive " + targetUsername + "? This account will no longer be able to log in.",
                "Archive user", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result == JOptionPane.OK_OPTION) {
            try {
                users.archive(targetUsername);
                log("Archived staff account " + targetUsername);
                refreshUsers();
            } catch (DatabaseException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        }
    }

    private JComponent reportsPage() {
        JPanel reportStats = new JPanel(new GridLayout(1, 3, 18, 0));
        reportStats.setOpaque(false);
        reportStats.add(Theme.statBox("This month", "1,942", "visits"));
        reportStats.add(Theme.statBox("New patients", "138", "registered"));
        reportStats.add(Theme.statBox("Avg. wait", "14", "minutes"));

        JTable table = Theme.table(Theme.model(
                new String[]{"Month", "Visits", "New patients", "Follow-ups"},
                new Object[][]{
                    {"September", "1,742", "121", "604"},
                    {"October",   "1,865", "129", "655"},
                    {"November",  "1,942", "138", "702"}
                }));

        JPanel body = new JPanel(new BorderLayout(0, 24));
        body.setOpaque(false);
        body.add(reportStats, BorderLayout.NORTH);
        body.add(Theme.scrollPane(table), BorderLayout.CENTER);

        return Theme.page("Reports", "Monthly visit summary.", body);
    }
}
