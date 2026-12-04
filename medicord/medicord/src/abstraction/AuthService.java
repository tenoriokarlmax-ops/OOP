package abstraction;

import model.User;

// PILLAR: Abstraction / Polymorphism (contract used by LoginFrame)
public interface AuthService {

    /**
     * @return the authenticated user
     * @throws exception.AuthException with the exact text the login screen shows
     */
    User authenticate(String role, String username, String password);
}
