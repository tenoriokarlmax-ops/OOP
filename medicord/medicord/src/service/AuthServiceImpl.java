package service;

import abstraction.AuthService;
import abstraction.UserRepository;
import exception.AuthException;
import exception.DatabaseException;
import exception.ValidationException;
import java.util.logging.Level;
import java.util.logging.Logger;
import model.User;

// PILLAR: Polymorphism (concrete AuthService; depends only on the UserRepository interface)
public class AuthServiceImpl implements AuthService {

    private static final Logger LOG = Logger.getLogger(AuthServiceImpl.class.getName());

    private final UserRepository users;

    public AuthServiceImpl(UserRepository users) {
        this.users = users;
    }

    @Override
    public User authenticate(String role, String username, String password) {
        // Same text for every rejection reason (wrong password, wrong role, unknown user,
        // archived, inactive) so the login screen never reveals which one it was.
        String invalid = "Invalid username or password for the " + role + " role.";
        try {
            User u = users.findByUsername(username);
            if (u == null
                    || u.isArchived()
                    || !"Active".equals(u.getStatus())
                    || !u.getRole().equals(role)
                    || !u.getPasswordHash().equals(PasswordHasher.hash(password))) {
                throw new AuthException(invalid);
            }
            return u;
        } catch (DatabaseException | ValidationException e) {
            String msg = "Unable to sign in right now. Please check the database connection.";
            LOG.log(Level.SEVERE, msg, e);
            throw new AuthException(msg, e);
        }
    }
}
