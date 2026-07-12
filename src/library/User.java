package library;

/**
 * Abstract base class for any person who can log in to the system.
 */
public abstract class User {
    protected String email;
    protected String passwordHash;
    protected String name;

    public User(String email, String passwordHash, String name) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.name = name;
    }

    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getName() { return name; }

    public abstract String getRole();
}
