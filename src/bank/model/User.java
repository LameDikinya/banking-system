package bank.model;

/** A login. Customers are linked to their Customer record; tellers are not. */
public class User {
    private final String username;
    private final byte[] salt;
    private final byte[] passwordHash;
    private final Role role;
    private final Customer customer;

    public User(String username, byte[] salt, byte[] passwordHash, Role role, Customer customer) {
        this.username = username;
        this.salt = salt;
        this.passwordHash = passwordHash;
        this.role = role;
        this.customer = customer;
    }

    public String getUsername() { return username; }
    public Role getRole() { return role; }
    public Customer getCustomer() { return customer; }

    /** Salt and hash are exposed only so the persistence layer can store them (never the plain password). */
    public byte[] getSalt() { return salt; }
    public byte[] getPasswordHash() { return passwordHash; }
}
