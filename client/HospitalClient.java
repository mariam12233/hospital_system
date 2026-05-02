package client;

import java.io.*;
import java.net.*;
import java.util.Scanner;

/**
 * Hospital System Client.
 * Connects to HospitalServer and provides an interactive menu.
 * Demonstrates exception handling, input validation, and socket communication.
 */
public class HospitalClient {

    private static final String HOST = "localhost";
    private static final int    PORT = 9090;

    private static Socket       socket;
    private static BufferedReader in;
    private static PrintWriter    out;
    private static final Scanner  scanner = new Scanner(System.in);

    // Session state
    private static String currentUserId   = null;
    private static String currentUserName = null;
    private static String currentRole     = null; // "PATIENT" or "DOCTOR"

    // ─────────────────────────────────────────────────────────────
    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║   Hospital Appointment Client v1.0   ║");
        System.out.println("╚══════════════════════════════════════╝");

        try {
            connect();
            String welcome = in.readLine();
            System.out.println("[SERVER] " + parseMessage(welcome));

            runMainLoop();

        } catch (ConnectException e) {
            System.err.println("ERROR: Cannot connect to server. Is it running?");
        } catch (IOException e) {
            System.err.println("Connection error: " + e.getMessage());
        } finally {
            closeResources();
        }
    }

    // ── Connection ────────────────────────────────────────────────
    private static void connect() throws IOException {
        socket = new Socket(HOST, PORT);
        in     = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out    = new PrintWriter(socket.getOutputStream(), true);
        System.out.println("Connected to " + HOST + ":" + PORT);
    }

    // ── Main event loop ───────────────────────────────────────────
    private static void runMainLoop() throws IOException {
        while (true) {
            if (currentUserId == null) {
                showGuestMenu();
            } else if ("PATIENT".equals(currentRole)) {
                showPatientMenu();
            } else if ("DOCTOR".equals(currentRole)) {
                showDoctorMenu();
            }
        }
    }

    // ═════════════════════════════════════════════════════════════
    //  GUEST MENU
    // ═════════════════════════════════════════════════════════════
    private static void showGuestMenu() throws IOException {
        System.out.println("\n──────────────────────────────");
        System.out.println("  MAIN MENU");
        System.out.println("──────────────────────────────");
        System.out.println("  1. Login");
        System.out.println("  2. Register as Patient");
        System.out.println("  3. Register as Doctor");
        System.out.println("  4. View Available Doctors");
        System.out.println("  0. Exit");
        System.out.println("──────────────────────────────");
        System.out.print("Choice: ");

        String choice = scanner.nextLine().trim();
        switch (choice) {
            case "1" -> doLogin();
            case "2" -> doRegisterPatient();
            case "3" -> doRegisterDoctor();
            case "4" -> doListDoctors();
            case "0" -> { doExit(); }
            default  -> System.out.println("Invalid choice. Try again.");
        }
    }

    // ═════════════════════════════════════════════════════════════
    //  PATIENT MENU
    // ═════════════════════════════════════════════════════════════
    private static void showPatientMenu() throws IOException {
        System.out.println("\n──────────────────────────────────────────");
        System.out.printf ("  PATIENT MENU  [%s - %s]%n", currentUserId, currentUserName);
        System.out.println("──────────────────────────────────────────");
        System.out.println("  1. View Available Doctors");
        System.out.println("  2. Book an Appointment");
        System.out.println("  3. View My Appointments");
        System.out.println("  4. Cancel an Appointment");
        System.out.println("  5. View My Prescriptions");
        System.out.println("  0. Logout");
        System.out.println("──────────────────────────────────────────");
        System.out.print("Choice: ");

        String choice = scanner.nextLine().trim();
        switch (choice) {
            case "1" -> doListDoctors();
            case "2" -> doBookAppointment();
            case "3" -> doViewMyAppointments();
            case "4" -> doCancelAppointment();
            case "5" -> doViewMyPrescriptions();
            case "0" -> doLogout();
            default  -> System.out.println("Invalid choice.");
        }
    }

    // ═════════════════════════════════════════════════════════════
    //  DOCTOR MENU
    // ═════════════════════════════════════════════════════════════
    private static void showDoctorMenu() throws IOException {
        System.out.println("\n──────────────────────────────────────────");
        System.out.printf ("  DOCTOR MENU  [Dr. %s - %s]%n", currentUserName, currentUserId);
        System.out.println("──────────────────────────────────────────");
        System.out.println("  1. View My Appointments");
        System.out.println("  2. Confirm an Appointment");
        System.out.println("  3. Complete an Appointment");
        System.out.println("  4. Write a Prescription");
        System.out.println("  5. Cancel an Appointment");
        System.out.println("  6. View Patient Info");
        System.out.println("  0. Logout");
        System.out.println("──────────────────────────────────────────");
        System.out.print("Choice: ");

        String choice = scanner.nextLine().trim();
        switch (choice) {
            case "1" -> doViewMyAppointments();
            case "2" -> doConfirmAppointment();
            case "3" -> doCompleteAppointment();
            case "4" -> doPrescribe();
            case "5" -> doCancelAppointment();
            case "6" -> doViewPatientInfo();
            case "0" -> doLogout();
            default  -> System.out.println("Invalid choice.");
        }
    }

    // ═════════════════════════════════════════════════════════════
    //  ACTION METHODS
    // ═════════════════════════════════════════════════════════════

    // ── Login ─────────────────────────────────────────────────────
    private static void doLogin() throws IOException {
        System.out.print("Email: ");
        String email = scanner.nextLine().trim();
        System.out.print("Password: ");
        String pass  = scanner.nextLine().trim();

        if (email.isEmpty() || pass.isEmpty()) {
            System.out.println("Email and password cannot be empty.");
            return;
        }

        String response = sendCommand("LOGIN|" + email + "|" + pass);
        if (response.startsWith("LOGIN_OK")) {
            String[] parts = response.split("\\|");
            currentRole     = parts[1];
            currentUserId   = parts[2];
            currentUserName = parts[3];
            System.out.println("✓ Login successful! Welcome, " + currentUserName
                               + " [" + currentRole + "]");
        } else {
            System.out.println("✗ " + parseError(response));
        }
    }

    // ── Register Patient ──────────────────────────────────────────
    private static void doRegisterPatient() throws IOException {
        System.out.println("\n── Register as Patient ──");
        System.out.print("Patient ID (e.g. P100): ");
        String id = scanner.nextLine().trim();
        System.out.print("Full Name: ");
        String name = scanner.nextLine().trim();
        System.out.print("Email: ");
        String email = scanner.nextLine().trim();
        System.out.print("Password: ");
        String pass = scanner.nextLine().trim();

        int age = readInt("Age: ", 0, 150);
        if (age == -1) return;

        System.out.print("Blood Type (e.g. A+, O-): ");
        String blood = scanner.nextLine().trim();
        System.out.print("Medical History (or 'None'): ");
        String history = scanner.nextLine().trim();
        if (history.isEmpty()) history = "None";

        String response = sendCommand(
            "REGISTER|PATIENT|" + id + "|" + name + "|" + email + "|"
            + pass + "|" + age + "|" + blood + "|" + history
        );
        printServerResponse(response);
    }

    // ── Register Doctor ───────────────────────────────────────────
    private static void doRegisterDoctor() throws IOException {
        System.out.println("\n── Register as Doctor ──");
        System.out.print("Doctor ID (e.g. D100): ");
        String id = scanner.nextLine().trim();
        System.out.print("Full Name: ");
        String name = scanner.nextLine().trim();
        System.out.print("Email: ");
        String email = scanner.nextLine().trim();
        System.out.print("Password: ");
        String pass = scanner.nextLine().trim();
        System.out.print("Specialization: ");
        String spec = scanner.nextLine().trim();
        System.out.print("Schedule (e.g. Mon-Fri 09:00-17:00): ");
        String schedule = scanner.nextLine().trim();

        double fee = readDouble("Consultation Fee ($): ", 0, 10000);
        if (fee == -1) return;

        String response = sendCommand(
            "REGISTER|DOCTOR|" + id + "|" + name + "|" + email + "|"
            + pass + "|" + spec + "|" + schedule + "|" + fee
        );
        printServerResponse(response);
    }

    // ── List Doctors ──────────────────────────────────────────────
    private static void doListDoctors() throws IOException {
        String response = sendCommand("LIST_DOCTORS");
        if (response.startsWith("DOCTORS")) {
            String[] parts = response.split("\\|");
            System.out.println("\n╔════════╦══════════════════╦══════════════════╦"
                             + "══════════════════════╦══════════╗");
            System.out.printf("║ %-6s ║ %-16s ║ %-16s ║ %-20s ║ %-8s ║%n",
                              "ID", "Name", "Specialization", "Schedule", "Fee($)");
            System.out.println("╠════════╬══════════════════╬══════════════════╬"
                             + "══════════════════════╬══════════╣");
            for (int i = 1; i < parts.length; i++) {
                String[] d = parts[i].split(",");
                if (d.length >= 5) {
                    System.out.printf("║ %-6s ║ %-16s ║ %-16s ║ %-20s ║ %-8s ║%n",
                                      d[0], d[1], d[2], d[3], d[4]);
                }
            }
            System.out.println("╚════════╩══════════════════╩══════════════════╩"
                             + "══════════════════════╩══════════╝");
        } else {
            System.out.println(parseMessage(response));
        }
    }

    // ── Book Appointment ──────────────────────────────────────────
    private static void doBookAppointment() throws IOException {
        doListDoctors();
        System.out.print("\nDoctor ID: ");
        String doctorId = scanner.nextLine().trim();
        System.out.print("Date (YYYY-MM-DD): ");
        String date = scanner.nextLine().trim();
        System.out.print("Time (HH:MM): ");
        String time = scanner.nextLine().trim();
        System.out.print("Reason for visit: ");
        String reason = scanner.nextLine().trim();
        if (reason.isEmpty()) reason = "General consultation";

        String response = sendCommand(
            "BOOK|" + currentUserId + "|" + doctorId + "|" + date + "|" + time + "|" + reason
        );
        printServerResponse(response);
    }

    // ── View My Appointments ──────────────────────────────────────
    private static void doViewMyAppointments() throws IOException {
        String response = sendCommand("MY_APPOINTMENTS|" + currentUserId + "|" + currentRole);
        if (response.startsWith("APPOINTMENTS")) {
            String[] parts = response.split("\\|");
            System.out.println("\n── Your Appointments ───────────────────────────────────────────");
            System.out.printf("%-8s %-18s %-18s %-12s %-6s %-20s %-12s%n",
                              "ID", "Patient", "Doctor", "Date", "Time", "Reason", "Status");
            System.out.println("─".repeat(96));
            for (int i = 1; i < parts.length; i++) {
                String[] a = parts[i].split(",");
                if (a.length >= 7) {
                    System.out.printf("%-8s %-18s %-18s %-12s %-6s %-20s %-12s%n",
                                      a[0], a[1], a[2], a[3], a[4],
                                      a[5].replace(";", ","), a[6]);
                }
            }
            System.out.println("─".repeat(96));
        } else {
            System.out.println(parseMessage(response));
        }
    }

    // ── Cancel Appointment ────────────────────────────────────────
    private static void doCancelAppointment() throws IOException {
        System.out.print("Appointment ID to cancel: ");
        String apptId = scanner.nextLine().trim();
        if (apptId.isEmpty()) { System.out.println("Cancelled."); return; }

        String response = sendCommand("CANCEL|" + apptId + "|" + currentUserId);
        printServerResponse(response);
    }

    // ── View My Prescriptions ─────────────────────────────────────
    private static void doViewMyPrescriptions() throws IOException {
        String response = sendCommand("MY_PRESCRIPTIONS|" + currentUserId);
        if (response.startsWith("PRESCRIPTIONS")) {
            String[] parts = response.split("\\|");
            System.out.println("\n── Your Prescriptions ─────────────────────────────────────────");
            System.out.printf("%-8s %-18s %-16s %-8s %-12s %-16s %-12s%n",
                              "RxID", "Doctor", "Medication", "Dosage", "Duration", "Notes", "Date");
            System.out.println("─".repeat(90));
            for (int i = 1; i < parts.length; i++) {
                String[] rx = parts[i].split(",");
                if (rx.length >= 7) {
                    System.out.printf("%-8s %-18s %-16s %-8s %-12s %-16s %-12s%n",
                                      rx[0], rx[1], rx[2], rx[3], rx[4],
                                      rx[5].replace(";", ","), rx[6]);
                }
            }
            System.out.println("─".repeat(90));
        } else {
            System.out.println(parseMessage(response));
        }
    }

    // ── Confirm Appointment (Doctor) ──────────────────────────────
    private static void doConfirmAppointment() throws IOException {
        System.out.print("Appointment ID to confirm: ");
        String apptId = scanner.nextLine().trim();
        String response = sendCommand("CONFIRM|" + apptId + "|" + currentUserId);
        printServerResponse(response);
    }

    // ── Complete Appointment (Doctor) ─────────────────────────────
    private static void doCompleteAppointment() throws IOException {
        System.out.print("Appointment ID to mark complete: ");
        String apptId = scanner.nextLine().trim();
        String response = sendCommand("COMPLETE|" + apptId + "|" + currentUserId);
        printServerResponse(response);
    }

    // ── Write Prescription (Doctor) ───────────────────────────────
    private static void doPrescribe() throws IOException {
        System.out.println("\n── Write Prescription ──");
        System.out.print("Appointment ID: ");
        String apptId = scanner.nextLine().trim();
        System.out.print("Medication name: ");
        String med = scanner.nextLine().trim();
        if (med.isEmpty()) { System.out.println("Medication cannot be empty."); return; }
        System.out.print("Dosage (e.g. 500mg): ");
        String dosage = scanner.nextLine().trim();
        System.out.print("Duration (e.g. 7 days): ");
        String duration = scanner.nextLine().trim();
        System.out.print("Additional notes: ");
        String notes = scanner.nextLine().trim();
        if (notes.isEmpty()) notes = "N/A";

        String response = sendCommand(
            "PRESCRIBE|" + apptId + "|" + currentUserId + "|"
            + med + "|" + dosage + "|" + duration + "|" + notes
        );
        printServerResponse(response);
    }

    // ── View Patient Info (Doctor) ────────────────────────────────
    private static void doViewPatientInfo() throws IOException {
        System.out.print("Patient ID: ");
        String patientId = scanner.nextLine().trim();
        String response  = sendCommand("PATIENT_INFO|" + patientId);
        if (response.startsWith("PATIENT_INFO_OK")) {
            String[] p = response.split("\\|");
            System.out.println("\n── Patient Record ─────────────────────────");
            System.out.println("  ID       : " + p[1]);
            System.out.println("  Name     : " + p[2]);
            System.out.println("  Age      : " + p[3]);
            System.out.println("  Blood    : " + p[4]);
            System.out.println("  History  : " + p[5]);
            System.out.println("─".repeat(44));
        } else {
            System.out.println(parseError(response));
        }
    }

    // ── Logout ────────────────────────────────────────────────────
    private static void doLogout() throws IOException {
        String response = sendCommand("LOGOUT");
        System.out.println(parseMessage(response));
        currentUserId   = null;
        currentUserName = null;
        currentRole     = null;
    }

    // ── Exit ──────────────────────────────────────────────────────
    private static void doExit() throws IOException {
        if (currentUserId != null) doLogout();
        System.out.println("Goodbye!");
        closeResources();
        System.exit(0);
    }

    // ═════════════════════════════════════════════════════════════
    //  UTILITY METHODS
    // ═════════════════════════════════════════════════════════════

    /** Send a command to the server and return the response line. */
    private static String sendCommand(String command) throws IOException {
        out.println(command);
        String response = in.readLine();
        if (response == null) throw new IOException("Server closed the connection");
        System.out.println("[SERVER RAW] " + response); // debug – remove in prod
        return response;
    }

    /** Print a formatted server response. */
    private static void printServerResponse(String response) {
        if (response.startsWith("ERROR")) {
            System.out.println("✗ " + parseError(response));
        } else {
            System.out.println("✓ " + parseMessage(response));
        }
    }

    /** Extract message after the first pipe. */
    private static String parseMessage(String response) {
        int idx = response.indexOf('|');
        return (idx >= 0) ? response.substring(idx + 1) : response;
    }

    /** Extract error message. */
    private static String parseError(String response) {
        return parseMessage(response);
    }

    /** Read an integer from the user with validation. Returns -1 on invalid input. */
    private static int readInt(String prompt, int min, int max) {
        System.out.print(prompt);
        String raw = scanner.nextLine().trim();
        try {
            int val = Integer.parseInt(raw);
            if (val < min || val > max) {
                System.out.println("Value must be between " + min + " and " + max);
                return -1;
            }
            return val;
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid number.");
            return -1;
        }
    }

    /** Read a double from the user with validation. Returns -1 on invalid input. */
    private static double readDouble(String prompt, double min, double max) {
        System.out.print(prompt);
        String raw = scanner.nextLine().trim();
        try {
            double val = Double.parseDouble(raw);
            if (val < min || val > max) {
                System.out.println("Value must be between " + min + " and " + max);
                return -1;
            }
            return val;
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid number.");
            return -1;
        }
    }

    /** Close all socket resources. */
    private static void closeResources() {
        try {
            if (in     != null) in.close();
            if (out    != null) out.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            System.err.println("Error closing resources: " + e.getMessage());
        }
    }
}