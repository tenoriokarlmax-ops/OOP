package abstraction;

import java.util.List;
import model.Patient;

// PILLAR: Abstraction (repository contract)
public interface PatientRepository {
    List<Patient> findAll();
    Patient findById(String id);       // null only when no such patient exists
    void save(Patient patient);        // assigns the next P-XXXX id when patient.getId() == null
    void update(Patient patient);
    // no delete - patients are medical records
}
