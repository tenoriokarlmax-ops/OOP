package model;

import exception.ValidationException;
import java.time.LocalDate;
import java.time.LocalTime;

// PILLAR: Encapsulation
/** A scheduled visit. patientName / doctorName are display values filled in by joins. */
public class Appointment {

    private int id;
    private String patientId;
    private String patientName = "";
    private String doctorUsername;
    private String doctorName = "";
    private LocalDate appointmentDate;
    private LocalTime appointmentTime;
    private String reason;
    private String status;

    /** Needed by JDBC row mapping. */
    public Appointment() {
    }

    public Appointment(int id, String patientId, String doctorUsername,
                       LocalDate appointmentDate, LocalTime appointmentTime,
                       String reason, String status) {
        this.setId(id);
        this.setPatientId(patientId);
        this.setDoctorUsername(doctorUsername);
        this.setAppointmentDate(appointmentDate);
        this.setAppointmentTime(appointmentTime);
        this.setReason(reason);
        this.setStatus(status);
    }

    public int getId() {
        return id;
    }

    /** 0 means "not saved yet". */
    public void setId(int id) {
        if (id < 0) {
            throw new ValidationException("Appointment ID cannot be negative.");
        }
        this.id = id;
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = Validators.required("Patient", patientId, 10);
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = Validators.optional("Patient name", patientName, 100);
    }

    public String getDoctorUsername() {
        return doctorUsername;
    }

    public void setDoctorUsername(String doctorUsername) {
        this.doctorUsername = Validators.required("Doctor", doctorUsername, 30);
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = Validators.optional("Doctor name", doctorName, 100);
    }

    public LocalDate getAppointmentDate() {
        return appointmentDate;
    }

    public void setAppointmentDate(LocalDate appointmentDate) {
        if (appointmentDate == null) {
            throw new ValidationException("Appointment date is required.");
        }
        this.appointmentDate = appointmentDate;
    }

    public LocalTime getAppointmentTime() {
        return appointmentTime;
    }

    public void setAppointmentTime(LocalTime appointmentTime) {
        if (appointmentTime == null) {
            throw new ValidationException("Appointment time is required.");
        }
        this.appointmentTime = appointmentTime;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = Validators.required("Reason", reason, 150);
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = Validators.oneOf("Status", status, "Waiting", "In consultation", "Done");
    }
}
