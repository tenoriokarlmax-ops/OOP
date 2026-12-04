package abstraction;

import java.util.List;
import model.Activity;

// PILLAR: Abstraction (repository contract for the activity log)
public interface ActivityRepository {
    void log(String username, String action);   // append one line
    List<Activity> findRecent(int limit);       // newest first
}
