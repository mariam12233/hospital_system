package server;

import common.*;
import java.io.*;
import java.net.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Multi-threaded Hospital Server.
 * – Loads data from CSV files on start-up.
 * – Spawns a ClientHandler thread for every connected client.
 * – Saves data back to CSV files on shutdown.
 */
public class HospitalServer {

    // ── Configuration ─────────────────────────────────────────────
    static final int PORT = 9090;

    // ── Data directories / files ──────────────────────────────────
    static final String DATA_DIR          = "server/data/";
    static final String USERS_CSV         = DATA_DIR + "users.csv";
    static final String APPOINTMENTS_CSV  = DATA_DIR + "appointments.csv";
    static final String PRESCRIPTIONS_CSV = DATA_DIR + "prescriptions.csv";

    // ── Shared repositories (thread-safe access via synchronized) ──
    static final Repository<Patient>     patients     = new Repository<>();
    static final Repository<Doctor>      doctors      = new Repository<>();
    static final Repository<Appointment> appointments = new Repository<>();
    static final Repository<Prescription> prescriptions = new Repository<>();

    // ── ID counters ───────────────────────────────────────────────
    static final AtomicInteger appointmentCounter  = new AtomicInteger(1000);
    static final AtomicInteger prescriptionCounter = new AtomicInteger(5000);

    // ── Thread pool ───────────────────────────────────────────────
    private static final ExecutorService pool = Executors.newCachedThreadPool();

    // ─────────────────────────────────────────────────────────────
    public static void main(String[] args) {

        ensureDataDirectory();
        loadData();

        // Seed demo data if empty
        seedDemoData();

        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║   Hospital Appointment Server v1.0   ║");
        System.out.println("╠══════════════════════════════════════╣");
        System.out.printf ("║  Patients: %-5d  Doctors: %-5d      ║%n",
                           patients.size(), doctors.size());
        System.out.println("╠══════════════════════════════════════╣");
        System.out.printf ("║  Listening on port %-18d║%n", PORT);
        System.out.println("╚══════════════════════════════════════╝");

        // Shutdown hook – save data when server stops
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\n[SERVER] Shutdown detected – saving data...");
            saveData();
            pool.shutdownNow();
            System.out.println("[SERVER] Goodbye.");
        }));

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("[SERVER] New connection from "
                                   + clientSocket.getInetAddress().getHostAddress());
                pool.execute(new ClientHandler(clientSocket));
            }
        } catch (IOException e) {
            System.err.println("[SERVER] Fatal error: " + e.getMessage());
        }
    }

    // ── Data persistence ──────────────────────────────────────────

    private static void ensureDataDirectory() {
        File dir = new File(DATA_DIR);
        if (!dir.exists()) dir.mkdirs();
    }

    /** Load all CSV files into repositories. */
    static synchronized void loadData() {
        loadUsers();
        loadAppointments();
        loadPrescriptions();
        System.out.println("[SERVER] Data loaded successfully.");
    }

    private static void loadUsers() {
        File f = new File(USERS_CSV);
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split(",", 8);
                if (parts.length < 5) continue;
                String role = parts[4];
                if ("PATIENT".equals(role)) {
                    Patient p = Patient.fromCSV(line);
                    patients.put(p.getId(), p);
                    updateCounter(p.getId(), "P");
                } else if ("DOCTOR".equals(role)) {
                    Doctor d = Doctor.fromCSV(line);
                    doctors.put(d.getId(), d);
                }
            }
        } catch (IOException e) {
            System.err.println("[SERVER] Could not load users.csv: " + e.getMessage());
        }
    }

    private static void loadAppointments() {
        File f = new File(APPOINTMENTS_CSV);
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                Appointment a = Appointment.fromCSV(line);
                appointments.put(a.getAppointmentId(), a);
                // keep counter above existing IDs
                try {
                    int id = Integer.parseInt(a.getAppointmentId().replace("A", ""));
                    if (id >= appointmentCounter.get())
                        appointmentCounter.set(id + 1);
                } catch (NumberFormatException ignored) {}
            }
        } catch (IOException e) {
            System.err.println("[SERVER] Could not load appointments.csv: " + e.getMessage());
        }
    }

    private static void loadPrescriptions() {
        File f = new File(PRESCRIPTIONS_CSV);
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                Prescription rx = Prescription.fromCSV(line);
                prescriptions.put(rx.getPrescriptionId(), rx);
                try {
                    int id = Integer.parseInt(rx.getPrescriptionId().replace("RX", ""));
                    if (id >= prescriptionCounter.get())
                        prescriptionCounter.set(id + 1);
                } catch (NumberFormatException ignored) {}
            }
        } catch (IOException e) {
            System.err.println("[SERVER] Could not load prescriptions.csv: " + e.getMessage());
        }
    }

    /** Save all repositories back to CSV. */
    static synchronized void saveData() {
        saveList(USERS_CSV,         getAllPersonsCSV());
        saveList(APPOINTMENTS_CSV,  toCSVLines(appointments.getAll()));
        saveList(PRESCRIPTIONS_CSV, toCSVLines(prescriptions.getAll()));
        System.out.println("[SERVER] Data saved.");
    }

    private static List<String> getAllPersonsCSV() {
        List<String> lines = new ArrayList<>();
        patients.getAll().forEach(p -> lines.add(p.toCSV()));
        doctors.getAll().forEach(d -> lines.add(d.toCSV()));
        return lines;
    }

    private static <T extends Manageable> List<String> toCSVLines(List<T> list) {
        List<String> lines = new ArrayList<>();
        list.forEach(item -> lines.add(item.toCSV()));
        return lines;
    }

    private static void saveList(String filePath, List<String> lines) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filePath))) {
            lines.forEach(pw::println);
        } catch (IOException e) {
            System.err.println("[SERVER] Could not save " + filePath + ": " + e.getMessage());
        }
    }

    // ── Helper ────────────────────────────────────────────────────

    /** Generate next appointment ID. */
    static String nextAppointmentId() {
        return "A" + appointmentCounter.getAndIncrement();
    }

    /** Generate next prescription ID. */
    static String nextPrescriptionId() {
        return "RX" + prescriptionCounter.getAndIncrement();
    }

    private static void updateCounter(String id, String prefix) {
        try {
            int n = Integer.parseInt(id.replace(prefix, ""));
        } catch (NumberFormatException ignored) {}
    }

    // ── Demo / seed data ──────────────────────────────────────────
    private static void seedDemoData() {
        if (doctors.size() == 0) {
            doctors.put("D001", new Doctor("D001", "Alice Smith",  "alice@hospital.com",
                        "doc123", "Cardiology",     "Mon-Fri 09:00-17:00", 150.0));
            doctors.put("D002", new Doctor("D002", "Bob Johnson",  "bob@hospital.com",
                        "doc456", "Neurology",      "Mon-Thu 10:00-16:00", 200.0));
            doctors.put("D003", new Doctor("D003", "Carol White",  "carol@hospital.com",
                        "doc789", "General Practice","Tue-Sat 08:00-14:00", 100.0));
        }
        if (patients.size() == 0) {
            patients.put("P001", new Patient("P001", "David Brown", "david@email.com",
                         "pass123", 35, "A+", "Hypertension"));
            patients.put("P002", new Patient("P002", "Emma Wilson", "emma@email.com",
                         "pass456", 28, "O-", "None"));
        }
    }
}