package abstraction;

import java.time.LocalDate;

// PILLAR: Abstraction (repository contract for the end-of-day close)
public interface ClinicDayRepository {
    boolean isClosed(LocalDate date);                 // false when the day was never closed
    void closeDay(LocalDate date, String closedBy);   // marks the day Closed; nothing is deleted
}
