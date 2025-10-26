package model;

/**
 * User class represents the User entity in the system.
 * It is a Plain Old Java Object (POJO) used to hold user data.
 */
public class User {
    private int id;
    private String username;
    private String fullName;
    private String role; // e.g., "ADMIN", "RESIDENT"
    private String passwordHash; // Stored hash for authentication

    /**
     * Constructor used when fetching a complete user record from the database.
     */
    public User(int id, String username, String fullName, String role, String passwordHash) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.passwordHash = passwordHash;
    }

    // --- Getters ---

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getRole() {
        return role;
    }

    // IMPORTANT: Only expose the password hash for internal DAO logic (like verification).
    public String getPasswordHash() {
        return passwordHash;
    }

    // --- Utility Methods ---

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(role);
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", fullName='" + fullName + '\'' +
                ", role='" + role + '\'' +
                '}';
    }
}
