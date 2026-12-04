package abstraction;

import java.time.LocalDate;

// PILLAR: Abstraction (read-only counts for the Admin Overview)
public interface StatsRepository {
    int countPatients();
    int countVisitsOn(LocalDate date);
    int countActiveDoctors();
    int countActiveStaff();     // every account that is not archived
}
