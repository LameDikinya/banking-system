package bank.model;

import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Registers users and checks their credentials. */
public class AuthService {
    public static final int MIN_PASSWORD_LENGTH = 6;

    private final Map<String, User> users = new HashMap<>();

    public User registerUser(String username, String password, Role role, Customer customer) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        if (role == Role.CUSTOMER && customer == null) {
            throw new IllegalArgumentException("A customer login must be linked to a customer.");
        }
        if (isUsernameTaken(username)) {
            throw new IllegalArgumentException("That username is already taken.");
        }
        byte[] salt = PasswordHasher.newSalt();
        User user = new User(username.trim(), salt, PasswordHasher.hash(password, salt), role, customer);
        users.put(key(username), user);
        return user;
    }

    /** Adds a user loaded from storage (used by the persistence layer). */
    public void restoreUser(User user) {
        users.put(key(user.getUsername()), user);
    }

    public java.util.Collection<User> getUsers() {
        return java.util.Collections.unmodifiableCollection(users.values());
    }

    public boolean isUsernameTaken(String username) {
        return username != null && users.containsKey(key(username));
    }

    /** Returns the user if the credentials are correct, otherwise empty. */
    public Optional<User> authenticate(String username, String password) {
        if (username == null || password == null) {
            return Optional.empty();
        }
        User user = users.get(key(username));
        if (user == null) {
            return Optional.empty();
        }
        byte[] attempt = PasswordHasher.hash(password, user.getSalt());
        return MessageDigest.isEqual(attempt, user.getPasswordHash()) ? Optional.of(user) : Optional.empty();
    }

    private static String key(String username) { return username.trim().toLowerCase(); }
}
