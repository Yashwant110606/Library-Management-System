package library;

public class AuthService {

    private final LibraryData data;

    public AuthService(LibraryData data) {
        this.data = data;
    }

    /**
     * Authenticates a user by email + password.
     * Returns the authenticated User object, or null if authentication fails.
     */
    public User login(String email, String rawPassword) {
        User user = data.findUser(email);
        if (user == null) return null;
        if (!user.getPasswordHash().equals(PasswordUtil.hash(rawPassword))) return null;
        if (user instanceof Borrower && !((Borrower) user).isActive()) return null; // closed account
        return user;
    }
}
