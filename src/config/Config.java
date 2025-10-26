package config;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles database connection and low-level utility operations.
 * NOTE: The class name has been corrected to 'Config' (uppercase C) to follow Java conventions.
 */
public class Config { // CORRECTED CLASS NAME to follow Java conventions!

    // Connection Method to SQLite (Changed to non-static 'connect' for consistency with class usage)
    public Connection connect() {
        Connection con = null;
        try {
            // Loading the driver is usually not needed in modern Java, but kept for compatibility
            Class.forName("org.sqlite.JDBC"); 
            
            con = DriverManager.getConnection("jdbc:sqlite:barangay.db"); 
        } catch (Exception e) {
            System.err.println("Connection Failed: " + e);
        }
        return con;
    }

    /**
     * Executes a given SQL query for creation (e.g., table creation).
     * @param sql The SQL statement to execute.
     */
    public void executeUpdate(String sql) {
        try (Connection conn = connect(); // Use the instance method connect()
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            if (!e.getMessage().contains("already exists")) {
                 System.out.println("Error executing SQL: " + e.getMessage());
            }
        }
    }
    
    //-----------------------------------------------
    // INSERT METHOD
    //-----------------------------------------------
    
    public boolean addRecord(String sql, Object... values) {
        try (Connection conn = connect(); // Use the instance method connect()
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            // Loop through the values and set them in the prepared statement dynamically
            for (int i = 0; i < values.length; i++) {
                pstmt.setObject(i + 1, values[i]); // Simplifies setting all types generically
            }

            int affectedRows = pstmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            System.out.println("Error adding record: " + e.getMessage());
            return false;
        }
    }
    
    // NOTE: addRecordAndReturnId has been simplified in the final app structure
    // but the original version is kept here for reference if you need it.
    public int addRecordAndReturnId(String query, Object... params) {
        int generatedId = -1;
        try (Connection conn = connect(); // Use the instance method connect()
             PreparedStatement pstmt = conn.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {

            for (int i = 0; i < params.length; i++) {
                pstmt.setObject(i + 1, params[i]);
            }

            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedId = rs.getInt(1);
                    }
                }
            }
            // System.out.println("Record inserted successfully with ID: " + generatedId); // Removed for runtime cleanliness
        } catch (SQLException e) {
            System.out.println("Error inserting record: " + e.getMessage());
        }
        return generatedId;
    }


    //-----------------------------------------------
    // VIEW / FETCH METHODS
    //-----------------------------------------------
    
    // Dynamic view method to display records from any table (Console Output)
    public void viewRecords(String sqlQuery, String[] columnHeaders, String[] columnNames, Object... params) {
         if (columnHeaders.length != columnNames.length) {
            System.out.println("Error: Mismatch between column headers and column names.");
            return;
        }

        List<Map<String, Object>> records = fetchRecords(sqlQuery, params);

        if (records.isEmpty()) {
            System.out.println("No records found.");
            return;
        }

        // Determine column widths
        int[] colWidths = new int[columnNames.length];
        for (int i = 0; i < columnHeaders.length; i++) {
            colWidths[i] = columnHeaders[i].length();
        }

        for (Map<String, Object> record : records) {
            for (int i = 0; i < columnNames.length; i++) {
                String value = String.valueOf(record.get(columnNames[i]));
                if (value.length() > colWidths[i]) {
                    colWidths[i] = value.length();
                }
            }
        }

        // Adjust for padding
        for (int i = 0; i < colWidths.length; i++) {
            colWidths[i] += 2;
        }
        
        // Print Separator Line
        printSeparator(colWidths);

        // Print Headers
        for (int i = 0; i < columnHeaders.length; i++) {
            System.out.printf("| %-" + (colWidths[i] - 1) + "s", columnHeaders[i]);
        }
        System.out.println("|");

        // Print Separator Line
        printSeparator(colWidths);
        
        // Print Data
        for (Map<String, Object> record : records) {
            for (int i = 0; i < columnNames.length; i++) {
                String value = String.valueOf(record.get(columnNames[i]));
                 // Simple truncation for long data (e.g., descriptions)
                if (value.length() > 50) { 
                    value = value.substring(0, 47) + "...";
                }
                
                // Ensure value fits the calculated width
                int printWidth = colWidths[i] - 1;
                if (value.length() > printWidth) {
                    value = value.substring(0, printWidth - 3) + "...";
                }
                
                System.out.printf("| %-" + printWidth + "s", value);
            }
            System.out.println("|");
        }
        
        // Print Separator Line
        printSeparator(colWidths);
    }
    
    private void printSeparator(int[] colWidths) {
        for (int width : colWidths) {
            System.out.print("+" + "-".repeat(width));
        }
        System.out.println("+");
    }

    // Method to fetch records into a list of maps (useful for processing data internally)
    public List<Map<String, Object>> fetchRecords(String sqlQuery, Object... values) {
        List<Map<String, Object>> records = new ArrayList<>();

        try (Connection conn = connect();
             PreparedStatement pstmt = conn.prepareStatement(sqlQuery)) {

            for (int i = 0; i < values.length; i++) {
                pstmt.setObject(i + 1, values[i]);
            }

            try (ResultSet rs = pstmt.executeQuery()) {
                ResultSetMetaData metaData = rs.getMetaData();
                int columnCount = metaData.getColumnCount();

                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    for (int i = 1; i <= columnCount; i++) {
                        row.put(metaData.getColumnName(i), rs.getObject(i));
                    }
                    records.add(row);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error fetching records: " + e.getMessage());
        }

        return records;
    }

    //-----------------------------------------------
    // UPDATE METHOD
    //-----------------------------------------------
    
    public void updateRecord(String sql, Object... values) {
        try (Connection conn = connect(); // Use the instance method connect()
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            // Loop through the values and set them in the prepared statement dynamically
            for (int i = 0; i < values.length; i++) {
                pstmt.setObject(i + 1, values[i]); // Simplifies setting all types generically
            }

            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                // System.out.println("Record updated successfully!"); // Removed for runtime cleanliness
            } else {
                System.out.println("Update attempted but no record was found or changed.");
            }
        } catch (SQLException e) {
            System.out.println("Error updating record: " + e.getMessage());
        }
    }
    
    //-----------------------------------------------
    // DELETE METHOD
    //-----------------------------------------------
    
    public void deleteRecord(String sql, Object... values) {
        try (Connection conn = connect(); // Use the instance method connect()
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            // Loop through the values and set them in the prepared statement dynamically
            for (int i = 0; i < values.length; i++) {
                 pstmt.setObject(i + 1, values[i]); // Simplifies setting all types generically
            }

            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                // System.out.println("Record deleted successfully!"); // Removed for runtime cleanliness
            } else {
                System.out.println("Delete attempted but no record was found.");
            }
        } catch (SQLException e) {
            System.out.println("Error deleting record: " + e.getMessage());
        }
    }
    
    //-----------------------------------------------
    // PASSWORD UTILITY (Changed to non-static 'hashPassword' for instance use)
    //-----------------------------------------------
    
    public String hashPassword(String password) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            
            // Convert byte array to hex string
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashedBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            System.out.println("Error hashing password: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Helper method to verify a password against a stored hash.
     */
    public boolean verifyPassword(String rawPassword, String storedHash) {
        String hashOfRaw = hashPassword(rawPassword);
        return hashOfRaw != null && hashOfRaw.equals(storedHash);
    }
}