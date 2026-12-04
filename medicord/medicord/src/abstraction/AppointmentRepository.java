package abstraction;

import java.time.LocalDate;
import java.util.List;
import model.Appointment;

// PILLAR: Abstraction (repository contract)
public interface AppointmentRepository {
    List<Appointment> findAll();
    List<Appointment> findByDate(LocalDate date);
    List<Appointment> findByDoctor(String doctorUsername);
    void save(Appointment appointment);
    void update(Appointment appointment);
}
