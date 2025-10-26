package BarangayConnectApp;


import dao.UserDAO;
import model.User;
import config.Config;
    
import java.util.Scanner;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * The main class for the Barangay Connect Application (Command-Line Interface).
 * This manages the application flow, user roles, and menu navigation.
 * NOTE: Ensure all files are in their correct subdirectories (config, dao, model)
 * and the SQLite JDBC driver is in your classpath to run this successfully.
 * Initial Admin Login: username='admin', password='admin'
 */
public class BarangayConnectApp {

    private final Scanner scanner = new Scanner(System.in);
    // DAO and Config are instantiated here to be used by the application logic
    private final UserDAO userDAO = new UserDAO();
    private final Config config = new Config();
    private User currentUser = null;

    public static void main(String[] args) {
        BarangayConnectApp app = new BarangayConnectApp();
        app.initializeDatabase();
        app.run();
    }
    
    /**
     * Initializes the necessary tables (Users, Clearances, Reports).
     */
    private void initializeDatabase() {
        System.out.println("Initializing Barangay Connect Database (blotter.db)...");
        
        // 1. Create User Table and Default Admin
        userDAO.createTable();
        userDAO.createDefaultAdmin(); // Uses the DAO
        
        // 2. Create Clearance Request Table
        String clearanceSql = "CREATE TABLE IF NOT EXISTS clearances (" +
                              "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                              "user_id INTEGER NOT NULL," +
                              "full_name TEXT NOT NULL," +
                              "reason TEXT NOT NULL," +
                              "date_requested TEXT NOT NULL," +
                              "status TEXT NOT NULL," + // PENDING, APPROVED, REJECTED
                              "FOREIGN KEY(user_id) REFERENCES users(id)" +
                              ");";
        config.executeUpdate(clearanceSql);
        
        // 3. Create Report Table
        String reportSql = "CREATE TABLE IF NOT EXISTS reports (" +
                           "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                           "user_id INTEGER NOT NULL," +
                           "type TEXT NOT NULL," + // E.g., Noise, Pothole, Trash
                           "description TEXT NOT NULL," +
                           "date_submitted TEXT NOT NULL," +
                           "status TEXT NOT NULL," + // NEW, IN_PROGRESS, RESOLVED
                           "FOREIGN KEY(user_id) REFERENCES users(id)" +
                           ");";
        config.executeUpdate(reportSql);

        System.out.println("Database setup complete. Ready to run.");
    }
    
    // --- MAIN APPLICATION LOOP ---

    public void run() {
        System.out.println("\n--- Welcome to Barangay Connect ---");

        while (true) {
            if (currentUser == null) {
                showMainMenu();
            } else if (currentUser.getRole().equals("ADMIN")) {
                showAdminMenu();
            } else {
                showResidentMenu();
            }
        }
    }
    
    // --- LOGIN/MAIN MENU ---

    private void showMainMenu() {
        System.out.println("\n[MAIN MENU]");
        System.out.println("1. Log In (Admin: admin/admin)");
        System.out.println("2. Register as Resident");
        System.out.println("3. Exit");
        System.out.print("Enter choice: ");

        String choice = scanner.nextLine();

        switch (choice) {
            case "1":
                handleLogin();
                break;
            case "2":
                handleRegistration();
                break;
            case "3":
                System.out.println("Thank you for using Barangay Connect. Goodbye!");
                scanner.close();
                System.exit(0);
                break;
            default:
                System.out.println("Invalid choice. Please try again.");
        }
    }

    private void handleLogin() {
        System.out.print("Username: ");
        String username = scanner.nextLine();
        System.out.print("Password: ");
        String password = scanner.nextLine();

        // DAO is used here to abstract authentication logic
        currentUser = userDAO.authenticate(username, password);

        if (currentUser != null) {
            System.out.println("--- Login Successful! Welcome, " + currentUser.getFullName() + " (" + currentUser.getRole() + ") ---");
        } else {
            System.out.println("Login Failed. Invalid username or password.");
        }
    }

    private void handleRegistration() {
        System.out.println("\n[RESIDENT REGISTRATION]");
        System.out.print("Full Name: ");
        String fullName = scanner.nextLine();
        System.out.print("New Username: ");
        String username = scanner.nextLine();
        System.out.print("New Password: ");
        String password = scanner.nextLine();
        
        // DAO handles the hashing and insertion
        if (userDAO.registerUser(username, password, fullName)) {
            System.out.println("Registration successful! You can now log in.");
        } else {
            System.out.println("Registration failed. Try a different username.");
        }
    }
    
    // --- RESIDENT MENU ---

    private void showResidentMenu() {
        System.out.println("\n[RESIDENT MENU] - Logged in as: " + currentUser.getUsername());
        System.out.println("1. Submit Barangay Clearance Request");
        System.out.println("2. View My Clearance Requests");
        System.out.println("3. Submit Report/Complaint");
        System.out.println("4. View My Reports");
        System.out.println("5. Log Out");
        System.out.print("Enter choice: ");

        String choice = scanner.nextLine();

        switch (choice) {
            case "1":
                submitClearanceRequest();
                break;
            case "2":
                viewMyClearanceRequests();
                break;
            case "3":
                submitReport();
                break;
            case "4":
                viewMyReports();
                break;
            case "5":
                currentUser = null;
                System.out.println("Logged out successfully.");
                break;
            default:
                System.out.println("Invalid choice. Please try again.");
        }
    }
    
    private void submitClearanceRequest() {
        System.out.println("\n[NEW CLEARANCE REQUEST]");
        System.out.print("Reason for Clearance (e.g., Employment, Business Permit): ");
        String reason = scanner.nextLine();
        String date = LocalDate.now().toString();

        String sql = "INSERT INTO clearances (user_id, full_name, reason, date_requested, status) VALUES (?, ?, ?, ?, ?)";
        // DBConfig handles the direct SQL execution
        config.addRecord(sql, currentUser.getId(), currentUser.getFullName(), reason, date, "PENDING");
        System.out.println("Clearance request submitted successfully! Status: PENDING.");
    }
    
    private void viewMyClearanceRequests() {
        System.out.println("\n[MY CLEARANCE REQUESTS]");
        String sql = "SELECT id, reason, date_requested, status FROM clearances WHERE user_id = ?";
        String[] headers = {"ID", "REASON", "DATE", "STATUS"};
        String[] cols = {"id", "reason", "date_requested", "status"};
        
        // DBConfig handles formatting and output of records
        config.viewRecords(sql, headers, cols, currentUser.getId());
    }
    
    private void submitReport() {
        System.out.println("\n[NEW REPORT/COMPLAINT]");
        System.out.print("Type of Report (e.g., Pothole, Noise, Trash, Other): ");
        String type = scanner.nextLine();
        System.out.print("Description of Issue: ");
        String description = scanner.nextLine();
        String date = LocalDate.now().toString();

        String sql = "INSERT INTO reports (user_id, type, description, date_submitted, status) VALUES (?, ?, ?, ?, ?)";
        config.addRecord(sql, currentUser.getId(), type, description, date, "NEW");
        System.out.println("Report submitted successfully! Status: NEW.");
    }
    
    private void viewMyReports() {
        System.out.println("\n[MY REPORTS]");
        String sql = "SELECT id, type, description, date_submitted, status FROM reports WHERE user_id = ?";
        String[] headers = {"ID", "TYPE", "DESCRIPTION", "DATE", "STATUS"};
        String[] cols = {"id", "type", "description", "date_submitted", "status"};
        
        config.viewRecords(sql, headers, cols, currentUser.getId());
    }

    // --- ADMIN MENU ---
    
    private void showAdminMenu() {
        System.out.println("\n[ADMIN MENU] - Logged in as: " + currentUser.getUsername());
        System.out.println("1. View All Clearance Requests (PENDING)");
        System.out.println("2. Update Clearance Status");
        System.out.println("3. View All Reports (NEW/IN_PROGRESS)");
        System.out.println("4. Update Report Status");
        System.out.println("5. View All Residents");
        System.out.println("6. Log Out");
        System.out.print("Enter choice: ");

        String choice = scanner.nextLine();

        switch (choice) {
            case "1":
                viewAllClearanceRequests();
                break;
            case "2":
                updateClearanceStatus();
                break;
            case "3":
                viewAllReports();
                break;
            case "4":
                updateReportStatus();
                break;
            case "5":
                viewAllResidents();
                break;
            case "6":
                currentUser = null;
                System.out.println("Logged out successfully.");
                break;
            default:
                System.out.println("Invalid choice. Please try again.");
        }
    }
    
    private void viewAllClearanceRequests() {
        System.out.println("\n[ALL PENDING CLEARANCE REQUESTS]");
        String sql = "SELECT id, full_name, reason, date_requested, status FROM clearances WHERE status = 'PENDING'";
        String[] headers = {"REQ_ID", "NAME", "REASON", "DATE", "STATUS"};
        String[] cols = {"id", "full_name", "reason", "date_requested", "status"};
        
        config.viewRecords(sql, headers, cols);
    }
    
    private void updateClearanceStatus() {
        viewAllClearanceRequests();
        List<Map<String, Object>> pendingRequests = config.fetchRecords("SELECT id FROM clearances WHERE status = 'PENDING'");
        if (pendingRequests.isEmpty()) {
            System.out.println("No PENDING requests to update.");
            return;
        }
        
        System.out.print("Enter Request ID to update: ");
        int id;
        try {
            id = Integer.parseInt(scanner.nextLine());
        } catch (NumberFormatException e) {
            System.out.println("Invalid ID format.");
            return;
        }

        System.out.print("New Status (APPROVED/REJECTED): ");
        String status = scanner.nextLine().toUpperCase();

        if (status.equals("APPROVED") || status.equals("REJECTED")) {
            String sql = "UPDATE clearances SET status = ? WHERE id = ?";
            config.updateRecord(sql, status, id);
        } else {
            System.out.println("Invalid status. Must be APPROVED or REJECTED.");
        }
    }
    
    private void viewAllReports() {
        System.out.println("\n[ALL NEW & IN PROGRESS REPORTS]");
        String sql = "SELECT r.id, u.full_name, r.type, r.description, r.date_submitted, r.status FROM reports r JOIN users u ON r.user_id = u.id WHERE r.status IN ('NEW', 'IN_PROGRESS')";
        String[] headers = {"RPT_ID", "RESIDENT", "TYPE", "DESCRIPTION", "DATE", "STATUS"};
        String[] cols = {"id", "full_name", "type", "description", "date_submitted", "status"};
        
        config.viewRecords(sql, headers, cols);
    }
    
    private void updateReportStatus() {
        viewAllReports();
        List<Map<String, Object>> activeReports = config.fetchRecords("SELECT id FROM reports WHERE status IN ('NEW', 'IN_PROGRESS')");
        if (activeReports.isEmpty()) {
            System.out.println("No NEW or IN_PROGRESS reports to update.");
            return;
        }
        
        System.out.print("Enter Report ID to update: ");
        int id;
        try {
            id = Integer.parseInt(scanner.nextLine());
        } catch (NumberFormatException e) {
            System.out.println("Invalid ID format.");
            return;
        }
        
        System.out.print("New Status (IN_PROGRESS/RESOLVED): ");
        String status = scanner.nextLine().toUpperCase();

        if (status.equals("IN_PROGRESS") || status.equals("RESOLVED")) {
            String sql = "UPDATE reports SET status = ? WHERE id = ?";
            config.updateRecord(sql, status, id);
        } else {
            System.out.println("Invalid status. Must be IN_PROGRESS or RESOLVED.");
        }
    }

    private void viewAllResidents() {
        System.out.println("\n[ALL REGISTERED RESIDENTS]");
        String sql = "SELECT id, username, full_name FROM users WHERE role = 'RESIDENT'";
        String[] headers = {"ID", "USERNAME", "FULL NAME"};
        String[] cols = {"id", "username", "full_name"};
        
        config.viewRecords(sql, headers, cols);
    }
}
