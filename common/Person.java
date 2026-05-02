package common;

/**
 * Abstract base class for all persons in the system.
 * Demonstrates abstraction and encapsulation.
 */
public abstract class Person implements Manageable {

    // Encapsulated fields
    private String id;
    private String name;
    private String email;
    private String password;
    private String role; // "PATIENT" or "DOCTOR"

    // Constructor
    public Person(String id, String name, String email, String password, String role) {
        this.id       = id;
        this.name     = name;
        this.email    = email;
        this.password = password;
        this.role     = role;
    }

    // ── Getters ──────────────────────────────────────────────────
    public String getId()       { return id; }
    public String getName()     { return name; }
    public String getEmail()    { return email; }
    public String getPassword() { return password; }
    public String getRole()     { return role; }

    // ── Setters ──────────────────────────────────────────────────
    public void setName(String name)         { this.name     = name; }
    public void setEmail(String email)       { this.email    = email; }
    public void setPassword(String password) { this.password = password; }

    // ── Abstract method (polymorphism via overriding) ─────────────
    @Override
    public abstract String getInfo();

    // ── Concrete shared method ────────────────────────────────────
    @Override
    public boolean isValid() {
        return id    != null && !id.trim().isEmpty()
            && name  != null && !name.trim().isEmpty()
            && email != null && email.contains("@");
    }

    @Override
    public String toString() {
        return getInfo();
    }
}