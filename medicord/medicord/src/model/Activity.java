package model;

import java.time.LocalDateTime;

import exception.ValidationException;

// PILLAR: Encapsulation
/** One line of the Admin "Recent activity" log. */
public class Activity {

    private int id;
    private String username;
    private String action;
    private LocalDateTime createdAt;

    /** Needed by JDBC row mapping. */
    public Activity() {
    }

    public Activity(int id, String username, String action, LocalDateTime createdAt) {
        this.setId(id);
        this.setUsername(username);
        this.setAction(action);
        this.setCreatedAt(createdAt);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        if (id < 0) {
            throw new ValidationException("Activity ID cannot be negative.");
        }
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = Validators.required("Username", username, 30);
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = Validators.required("Action", action, 255);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        if (createdAt == null) {
            throw new ValidationException("Time is required.");
        }
        this.createdAt = createdAt;
    }
}
