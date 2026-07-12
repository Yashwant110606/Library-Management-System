package library;

public class Admin extends User {

    public Admin(String email, String passwordHash, String name) {
        super(email, passwordHash, name);
    }

    @Override
    public String getRole() { return "ADMIN"; }
}
