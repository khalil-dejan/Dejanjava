package dao;

import config.Config; // Corrected import to use 'Config'
import model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Data Access Object for the User entity.
 * Handles all CRUD operations and authentication logic for users.
 */
public class UserDAO {
    private final Config config = new Config(); // Instantiates the Config class

    /**
     * Creates the 'users' table if it does not exist.
     */
    public void createTable() {
        String sql = "CREATE TABLE IF NOT EXISTS users (" +
                     "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                     "username TEXT NOT NULL UNIQUE," +
                     "password_hash TEXT NOT NULL," +
                     "full_name TEXT NOT NULL," +
                     "role TEXT NOT NULL" + // ADMIN or RESIDENT
                     ");";
        config.executeUpdate(sql);
    }

    /**
     * Creates a default admin account if none exists.
     */
    public void createDefaultAdmin() {
        String defaultUsername = "admin";
        
        // 1. Check if admin already exists
        if (getUserByUsername(defaultUsername) == null) {
            String defaultPassword = "admin"; 
            String hash = config.hashPassword(defaultPassword); // Instance call
            
            String sql = "INSERT INTO users (username, password_hash, full_name, role) VALUES (?, ?, ?, ?)";
            config.addRecord(sql, defaultUsername, hash, "Barangay Admin", "ADMIN");
        }
    }

    /**
     * Authenticates a user based on username and password.
     * @param username The username provided by the user.
     * @param password The raw password provided by the user.
     * @return A User object if successful, otherwise null.
     */
    public User authenticate(String username, String password) {
        User user = getUserByUsername(username);
        
        if (user != null) {
            // Use Config utility to verify the raw password against the stored hash
            if (verifyPassword(password, user.getPasswordHash())) {
                return user; // Authentication successful
            }
        }
        return null; // Authentication failed
    }
    
    /**
     * Verifies a raw password against a stored hash.
     */
    private boolean verifyPassword(String rawPassword, String storedHash) {
        // Use the Config utility to handle the hash comparison
        String hashOfRaw = config.hashPassword(rawPassword);
        return hashOfRaw != null && hashOfRaw.equals(storedHash);
    }

    /**
     * Registers a new resident user.
     * @param username The desired username.
     * @param password The raw password.
     * @param fullName The user's full name.
     * @return true if registration was successful, false otherwise.
     */
    public boolean registerUser(String username, String password, String fullName) {
        if (getUserByUsername(username) != null) {
            System.out.println("Error: Username already exists.");
            return false;
        }

        String hash = config.hashPassword(password);
        String sql = "INSERT INTO users (username, password_hash, full_name, role) VALUES (?, ?, ?, ?)";
        
        return config.addRecord(sql, username, hash, fullName, "RESIDENT");
    }

    /**
     * Helper method to fetch a User object by username.
     */
    private User getUserByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        
        try (Connection conn = config.connect(); // Instance call
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                // Map the ResultSet data directly to the User Model
                return new User(
                    rs.getInt("id"),
                    rs.getString("username"),
                    rs.getString("full_name"),
                    rs.getString("role"),
                    rs.getString("password_hash")
                );
            }
        } catch (SQLException e) {
            System.err.println("Database error in getUserByUsername: " + e.getMessage());
        }
        return null;
    }
}