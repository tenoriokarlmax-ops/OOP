package model;

import exception.ValidationException;

// PILLAR: Encapsulation + Inheritance (User extends Person)
/** A staff account: Admin, Receptionist or Doctor. */
public class User extends Person {

    private String username;
    private String passwordHash;
    private String role;
    private String status;
    private boolean archived;

    /** Needed by JDBC row mapping. */
    public User() {
        super();
    }

    public User(String fullName, String username, String passwordHash,
                String role, String status, boolean archived) {
        super(fullName);
        this.setUsername(username);
        this.setPasswordHash(passwordHash);
        this.setRole(role);
        this.setStatus(status);
        this.setArchived(archived);
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        String v = Validators.required("Username", username, 30);
        if (!Validators.USERNAME.matcher(v).matches()) {
            throw new ValidationException("Username must be 3-30 letters, digits or underscores.");
        }
        this.username = v;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = Validators.required("Password", passwordHash, 64);
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = Validators.oneOf("Role", role, "Admin", "Receptionist", "Doctor");
    }

    /** Stored status: "Active" or "Inactive" (archiving is a separate flag). */
    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = Validators.oneOf("Status", status, "Active", "Inactive");
    }

    public boolean isArchived() {
        return archived;
    }

    public void setArchived(boolean archived) {
        this.archived = archived;
    }

    /** Text shown in the Admin "Status" column: archived users show "Archived". */
    public String getDisplayStatus() {
        return archived ? "Archived" : status;
    }

    @Override
    public String getType() {
        return role;
    }
}
