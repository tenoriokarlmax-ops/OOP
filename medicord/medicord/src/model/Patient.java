package model;

import exception.ValidationException;
import java.time.LocalDate;

// PILLAR: Encapsulation + Inheritance (Patient extends Person)
/** A registered patient (medical record - never deleted). */
public class Patient extends Person {

    private String id;               // "P-1021"; null until the repository assigns it
    private String sex;
    private LocalDate birthDate;
    private String contactNumber;
    private String address;          // optional in the existing UI
    private String guardian;         // optional in the existing UI
    private LocalDate registeredDate;

    /** Needed by JDBC row mapping. */
    public Patient() {
        super();
    }

    public Patient(String id, String fullName, String sex, LocalDate birthDate,
                   String contactNumber, String address, String guardian,
                   LocalDate registeredDate) {
        super(fullName);
        this.setId(id);
        this.setSex(sex);
        this.setBirthDate(birthDate);
        this.setContactNumber(contactNumber);
        this.setAddress(address);
        this.setGuardian(guardian);
        this.setRegisteredDate(registeredDate);
    }

    public String getId() {
        return id;
    }

    /** null is allowed: the repository generates the next P-XXXX id on save. */
    public void setId(String id) {
        if (id == null) {
            this.id = null;
            return;
        }
        String v = id.trim();
        if (!Validators.PATIENT_ID.matcher(v).matches()) {
            throw new ValidationException("Patient ID format is invalid.");
        }
        this.id = v;
    }

    public String getSex() {
        return sex;
    }

    public void setSex(String sex) {
        this.sex = Validators.oneOf("Sex", sex, "Female", "Male");
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        if (birthDate == null) {
            throw new ValidationException("Date of birth is required.");
        }
        if (birthDate.isAfter(LocalDate.now())) {
            throw new ValidationException("Date of birth cannot be in the future.");
        }
        this.birthDate = birthDate;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        String v = Validators.required("Contact number", contactNumber, 15);
        if (!Validators.CONTACT.matcher(v).matches()) {
            throw new ValidationException("Contact number format is invalid.");
        }
        this.contactNumber = v;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = Validators.optional("Address", address, 255);
    }

    public String getGuardian() {
        return guardian;
    }

    public void setGuardian(String guardian) {
        this.guardian = Validators.optional("Guardian", guardian, 100);
    }

    public LocalDate getRegisteredDate() {
        return registeredDate;
    }

    public void setRegisteredDate(LocalDate registeredDate) {
        if (registeredDate == null) {
            throw new ValidationException("Registered date is required.");
        }
        this.registeredDate = registeredDate;
    }

    @Override
    public String getType() {
        return "Patient";
    }
}
