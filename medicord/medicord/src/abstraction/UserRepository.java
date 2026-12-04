package abstraction;

import java.util.List;
import model.User;

// PILLAR: Abstraction (repository contract)
public interface UserRepository {
    List<User> findAll();              // includes archived (Status shows "Archived")
    User findByUsername(String username); // null only when no such user exists
    void save(User user);              // Create
    void update(User user);            // Update (full name, role, status)
    void archive(String username);     // Soft delete - sets is_archived = 1 (NO hard delete)
}
