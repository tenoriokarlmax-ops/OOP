package model;

import exception.ValidationException;
import java.time.LocalDate;

// PILLAR: Encapsulation
/** A saved diagnosis + prescription (medical record - never deleted). */
public class Consultation {

    private int id;
    private String patientId;
    private String patientName = "";
    private String doctorUsername;
    private LocalDate consultationDate;
    private String diagnosis;
    private String prescription;

    /** Needed by JDBC row mapping. */
    public Consultation() {
    }

    public Consultation(int id, String patientId, String doctorUsername,
                        LocalDate consultationDate, String diagnosis, String prescription) {
        this.setId(id);
        this.setPatientId(patientId);
        this.setDoctorUsername(doctorUsername);
        this.setConsultationDate(consultationDate);
        this.setDiagnosis(diagnosis);
        this.setPrescription(prescription);
    }

    public int getId() {
        return id;
    }

    /** 0 means "not saved yet". */
    public void setId(int id) {
        if (id < 0) {
            throw new ValidationException("Consultation ID cannot be negative.");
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

    public LocalDate getConsultationDate() {
        return consultationDate;
    }

    public void setConsultationDate(LocalDate consultationDate) {
        if (consultationDate == null) {
            throw new ValidationException("Consultation date is required.");
        }
        this.consultationDate = consultationDate;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = Validators.required("Diagnosis", diagnosis, 2000);
    }

    public String getPrescription() {
        return prescription;
    }

    /** Blank becomes "None", matching the existing UI behaviour. */
    public void setPrescription(String prescription) {
        if (prescription == null || prescription.isBlank()) {
            this.prescription = "None";
        } else {
            this.prescription = Validators.required("Prescription", prescription, 255);
        }
    }
}
