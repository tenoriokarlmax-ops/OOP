package abstraction;

import java.util.List;
import model.Consultation;

// PILLAR: Abstraction (repository contract)
public interface ConsultationRepository {
    List<Consultation> findAll();                        // newest first
    List<Consultation> findByPatient(String patientId);  // newest first
    void save(Consultation consultation);
    void update(Consultation consultation);
    // no delete
}
