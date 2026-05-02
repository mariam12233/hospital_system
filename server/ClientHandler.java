package server;

import common.*;
import java.io.*;
import java.net.*;
import java.time.LocalDate;
import java.util.*;

/**
 * Handles one connected client in its own thread.
 * Demonstrates multithreading (Runnable).
 *
 * Protocol: client sends a command string, server replies with a result string.
 *
 * Commands:
 *   REGISTER|role|id|name|email|password|...
 *   LOGIN|email|password
 *   LIST_DOCTORS
 *   BOOK|patientId|doctorId|date|time|reason
 *   MY_APPOINTMENTS|userId|role
 *   CANCEL|appointmentId|requesterId
 *   CONFIRM|appointmentId|doctorId
 *   COMPLETE|appointmentId|doctorId
 *   PRESCRIBE|appointmentId|doctorId|medication|dosage|duration|notes
 *   MY_PRESCRIPTIONS|patientId
 *   PATIENT_INFO|patientId
 *   LOGOUT
 */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private BufferedReader  in;
    private PrintWriter     out;
    private Person          loggedInUser; // current session user

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try {
            in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            out.println("WELCOME|Hospital Appointment System v1.0");

            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                System.out.println("[HANDLER] Received: " + line);
                String response = processCommand(line);
                out.println(response);

                if (response.startsWith("LOGOUT_OK")) break;
            }

        } catch (IOException e) {
            System.out.println("[HANDLER] Client disconnected: " + e.getMessage());
        } finally {
            closeResources();
        }
    }

    // ── Command router ────────────────────────────────────────────

    private String processCommand(String rawInput) {
        String[] parts = rawInput.split("\\|", -1);
        if (parts.length == 0) return "ERROR|Empty command";

        String cmd = parts[0].toUpperCase();
        try {
            return switch (cmd) {
                case "REGISTER"         -> handleRegister(parts);
                case "LOGIN"            -> handleLogin(parts);
                case "LIST_DOCTORS"     -> handleListDoctors();
                case "BOOK"             -> handleBook(parts);
                case "MY_APPOINTMENTS"  -> handleMyAppointments(parts);
                case "CANCEL"           -> handleCancel(parts);
                case "CONFIRM"          -> handleConfirm(parts);
                case "COMPLETE"         -> handleComplete(parts);
                case "PRESCRIBE"        -> handlePrescribe(parts);
                case "MY_PRESCRIPTIONS" -> handleMyPrescriptions(parts);
                case "PATIENT_INFO"     -> handlePatientInfo(parts);
                case "LOGOUT"           -> handleLogout();
                default                 -> "ERROR|Unknown command: " + cmd;
            };
        } catch (Exception e) {
            return "ERROR|Server exception: " + e.getMessage();
        }
    }

    // ── REGISTER ──────────────────────────────────────────────────
    // REGISTER|PATIENT|id|name|email|password|age|bloodType|history
    // REGISTER|DOCTOR|id|name|email|password|spec|schedule|fee
    private String handleRegister(String[] p) {
        if (p.length < 9) return "ERROR|Insufficient registration data";

        String role = p[1].toUpperCase();
        String id   = p[2].trim();
        String name = p[3].trim();
        String email = p[4].trim();
        String pass  = p[5].trim();

        if (id.isEmpty() || name.isEmpty() || email.isEmpty() || pass.isEmpty())
            return "ERROR|Fields cannot be empty";
        if (!email.contains("@"))
            return "ERROR|Invalid email address";

        // Check duplicate
        if (HospitalServer.patients.contains(id) || HospitalServer.doctors.contains(id))
            return "ERROR|ID already exists: " + id;

        synchronized (HospitalServer.patients) {
            if ("PATIENT".equals(role)) {
                try {
                    int age = Integer.parseInt(p[6].trim());
                    if (age < 0 || age > 150) return "ERROR|Invalid age";
                    String bloodType = p[7].trim();
                    String history   = p[8].trim();
                    Patient patient  = new Patient(id, name, email, pass, age, bloodType, history);
                    HospitalServer.patients.put(id, patient);
                    HospitalServer.saveData();
                    return "REGISTER_OK|Patient registered: " + name;
                } catch (NumberFormatException e) {
                    return "ERROR|Age must be a number";
                }
            } else if ("DOCTOR".equals(role)) {
                String spec     = p[6].trim();
                String schedule = p[7].trim();
                try {
                    double fee  = Double.parseDouble(p[8].trim());
                    Doctor doc  = new Doctor(id, name, email, pass, spec, schedule, fee);
                    HospitalServer.doctors.put(id, doc);
                    HospitalServer.saveData();
                    return "REGISTER_OK|Doctor registered: Dr. " + name;
                } catch (NumberFormatException e) {
                    return "ERROR|Fee must be a number";
                }
            } else {
                return "ERROR|Unknown role: " + role;
            }
        }
    }

    // ── LOGIN ─────────────────────────────────────────────────────
    // LOGIN|email|password
    private String handleLogin(String[] p) {
        if (p.length < 3) return "ERROR|LOGIN requires email and password";
        String email = p[1].trim();
        String pass  = p[2].trim();

        // Search patients
        Optional<Patient> pt = HospitalServer.patients.filter(
            x -> x.getEmail().equalsIgnoreCase(email) && x.getPassword().equals(pass)
        ).stream().findFirst();

        if (pt.isPresent()) {
            loggedInUser = pt.get();
            return "LOGIN_OK|PATIENT|" + pt.get().getId() + "|" + pt.get().getName();
        }

        // Search doctors
        Optional<Doctor> doc = HospitalServer.doctors.filter(
            x -> x.getEmail().equalsIgnoreCase(email) && x.getPassword().equals(pass)
        ).stream().findFirst();

        if (doc.isPresent()) {
            loggedInUser = doc.get();
            return "LOGIN_OK|DOCTOR|" + doc.get().getId() + "|" + doc.get().getName();
        }

        return "ERROR|Invalid email or password";
    }

    // ── LIST_DOCTORS ──────────────────────────────────────────────
    private String handleListDoctors() {
        List<Doctor> list = HospitalServer.doctors.getAll();
        if (list.isEmpty()) return "NO_DOCTORS|No doctors registered";

        StringBuilder sb = new StringBuilder("DOCTORS");
        for (Doctor d : list) {
            sb.append("|").append(d.getId())
              .append(",").append(d.getName())
              .append(",").append(d.getSpecialization())
              .append(",").append(d.getSchedule())
              .append(",").append(d.getConsultationFee());
        }
        return sb.toString();
    }

    // ── BOOK ──────────────────────────────────────────────────────
    // BOOK|patientId|doctorId|date|time|reason
    private String handleBook(String[] p) {
        if (p.length < 6) return "ERROR|BOOK requires patientId,doctorId,date,time,reason";

        String patientId = p[1].trim();
        String doctorId  = p[2].trim();
        String date      = p[3].trim();
        String time      = p[4].trim();
        String reason    = p[5].trim();

        if (!HospitalServer.patients.contains(patientId))
            return "ERROR|Patient not found: " + patientId;
        if (!HospitalServer.doctors.contains(doctorId))
            return "ERROR|Doctor not found: " + doctorId;
        if (!isValidDate(date))
            return "ERROR|Invalid date format. Use YYYY-MM-DD";
        if (!isValidTime(time))
            return "ERROR|Invalid time format. Use HH:MM";

        // Check for duplicate booking (same patient + doctor + date + time)
        boolean duplicate = HospitalServer.appointments.filter(a ->
            a.getPatientId().equals(patientId) &&
            a.getDoctorId().equals(doctorId)   &&
            a.getDate().equals(date)           &&
            a.getTime().equals(time)           &&
            a.getStatus() != Appointment.Status.CANCELLED
        ).size() > 0;

        if (duplicate)
            return "ERROR|You already have an appointment with this doctor at that date/time";

        synchronized (HospitalServer.appointments) {
            String apptId   = HospitalServer.nextAppointmentId();
            Appointment appt = new Appointment(apptId, patientId, doctorId,
                                               date, time, reason,
                                               Appointment.Status.PENDING);
            HospitalServer.appointments.put(apptId, appt);
            HospitalServer.saveData();
            return "BOOK_OK|" + apptId + "|Appointment booked successfully. Status: PENDING";
        }
    }

    // ── MY_APPOINTMENTS ───────────────────────────────────────────
    // MY_APPOINTMENTS|userId|role
    private String handleMyAppointments(String[] p) {
        if (p.length < 3) return "ERROR|MY_APPOINTMENTS requires userId and role";

        String userId = p[1].trim();
        String role   = p[2].trim().toUpperCase();

        List<Appointment> list;
        if ("PATIENT".equals(role)) {
            list = HospitalServer.appointments.filter(a -> a.getPatientId().equals(userId));
        } else if ("DOCTOR".equals(role)) {
            list = HospitalServer.appointments.filter(a -> a.getDoctorId().equals(userId));
        } else {
            return "ERROR|Unknown role";
        }

        if (list.isEmpty()) return "NO_APPOINTMENTS|No appointments found";

        StringBuilder sb = new StringBuilder("APPOINTMENTS");
        for (Appointment a : list) {
            // Enrich with names
            String patientName = HospitalServer.patients.get(a.getPatientId())
                                    .map(Patient::getName).orElse("Unknown");
            String doctorName  = HospitalServer.doctors.get(a.getDoctorId())
                                    .map(Doctor::getName).orElse("Unknown");
            sb.append("|")
              .append(a.getAppointmentId()).append(",")
              .append(patientName).append(",")
              .append(doctorName).append(",")
              .append(a.getDate()).append(",")
              .append(a.getTime()).append(",")
              .append(a.getReason().replace(",", ";")).append(",")
              .append(a.getStatus());
        }
        return sb.toString();
    }

    // ── CANCEL ────────────────────────────────────────────────────
    // CANCEL|appointmentId|requesterId
    private String handleCancel(String[] p) {
        if (p.length < 3) return "ERROR|CANCEL requires appointmentId and requesterId";

        String apptId      = p[1].trim();
        String requesterId = p[2].trim();

        Optional<Appointment> opt = HospitalServer.appointments.get(apptId);
        if (opt.isEmpty()) return "ERROR|Appointment not found: " + apptId;

        Appointment appt = opt.get();
        if (!appt.getPatientId().equals(requesterId) &&
            !appt.getDoctorId().equals(requesterId))
            return "ERROR|Unauthorized: You are not part of this appointment";

        if (appt.getStatus() == Appointment.Status.CANCELLED)
            return "ERROR|Appointment already cancelled";
        if (appt.getStatus() == Appointment.Status.COMPLETED)
            return "ERROR|Cannot cancel a completed appointment";

        synchronized (HospitalServer.appointments) {
            appt.setStatus(Appointment.Status.CANCELLED);
            HospitalServer.saveData();
        }
        return "CANCEL_OK|Appointment " + apptId + " has been cancelled";
    }

    // ── CONFIRM ───────────────────────────────────────────────────
    // CONFIRM|appointmentId|doctorId
    private String handleConfirm(String[] p) {
        if (p.length < 3) return "ERROR|CONFIRM requires appointmentId and doctorId";

        String apptId   = p[1].trim();
        String doctorId = p[2].trim();

        Optional<Appointment> opt = HospitalServer.appointments.get(apptId);
        if (opt.isEmpty()) return "ERROR|Appointment not found";

        Appointment appt = opt.get();
        if (!appt.getDoctorId().equals(doctorId))
            return "ERROR|Unauthorized: Not your appointment";
        if (appt.getStatus() != Appointment.Status.PENDING)
            return "ERROR|Only PENDING appointments can be confirmed";

        synchronized (HospitalServer.appointments) {
            appt.setStatus(Appointment.Status.CONFIRMED);
            HospitalServer.saveData();
        }
        return "CONFIRM_OK|Appointment " + apptId + " confirmed";
    }

    // ── COMPLETE ──────────────────────────────────────────────────
    // COMPLETE|appointmentId|doctorId
    private String handleComplete(String[] p) {
        if (p.length < 3) return "ERROR|COMPLETE requires appointmentId and doctorId";

        String apptId   = p[1].trim();
        String doctorId = p[2].trim();

        Optional<Appointment> opt = HospitalServer.appointments.get(apptId);
        if (opt.isEmpty()) return "ERROR|Appointment not found";

        Appointment appt = opt.get();
        if (!appt.getDoctorId().equals(doctorId))
            return "ERROR|Unauthorized";
        if (appt.getStatus() != Appointment.Status.CONFIRMED)
            return "ERROR|Only CONFIRMED appointments can be marked complete";

        synchronized (HospitalServer.appointments) {
            appt.setStatus(Appointment.Status.COMPLETED);
            HospitalServer.saveData();
        }
        return "COMPLETE_OK|Appointment " + apptId + " marked as completed";
    }

    // ── PRESCRIBE ─────────────────────────────────────────────────
    // PRESCRIBE|appointmentId|doctorId|medication|dosage|duration|notes
    private String handlePrescribe(String[] p) {
        if (p.length < 7) return "ERROR|PRESCRIBE requires 6 fields after command";

        String apptId     = p[1].trim();
        String doctorId   = p[2].trim();
        String medication = p[3].trim();
        String dosage     = p[4].trim();
        String duration   = p[5].trim();
        String notes      = p[6].trim();

        if (medication.isEmpty())
            return "ERROR|Medication cannot be empty";

        Optional<Appointment> opt = HospitalServer.appointments.get(apptId);
        if (opt.isEmpty()) return "ERROR|Appointment not found: " + apptId;

        Appointment appt = opt.get();
        if (!appt.getDoctorId().equals(doctorId))
            return "ERROR|Unauthorized: Not your appointment";
        if (appt.getStatus() != Appointment.Status.COMPLETED &&
            appt.getStatus() != Appointment.Status.CONFIRMED)
            return "ERROR|Appointment must be CONFIRMED or COMPLETED to prescribe";

        synchronized (HospitalServer.prescriptions) {
            String rxId         = HospitalServer.nextPrescriptionId();
            String today        = LocalDate.now().toString();
            Prescription rx     = new Prescription(rxId, apptId, appt.getPatientId(),
                                                   doctorId, medication, dosage,
                                                   duration, notes, today);
            HospitalServer.prescriptions.put(rxId, rx);
            HospitalServer.saveData();
            return "PRESCRIBE_OK|" + rxId + "|Prescription issued for "
                   + appt.getPatientId() + " | " + medication + " " + dosage;
        }
    }

    // ── MY_PRESCRIPTIONS ──────────────────────────────────────────
    // MY_PRESCRIPTIONS|patientId
    private String handleMyPrescriptions(String[] p) {
        if (p.length < 2) return "ERROR|MY_PRESCRIPTIONS requires patientId";
        String patientId = p[1].trim();

        List<Prescription> list = HospitalServer.prescriptions.filter(
            rx -> rx.getPatientId().equals(patientId)
        );

        if (list.isEmpty()) return "NO_PRESCRIPTIONS|No prescriptions found";

        StringBuilder sb = new StringBuilder("PRESCRIPTIONS");
        for (Prescription rx : list) {
            String docName = HospitalServer.doctors.get(rx.getDoctorId())
                                .map(d -> "Dr. " + d.getName()).orElse("Unknown");
            sb.append("|")
              .append(rx.getPrescriptionId()).append(",")
              .append(docName).append(",")
              .append(rx.getMedication()).append(",")
              .append(rx.getDosage()).append(",")
              .append(rx.getDuration()).append(",")
              .append(rx.getNotes().replace(",", ";")).append(",")
              .append(rx.getIssuedDate());
        }
        return sb.toString();
    }

    // ── PATIENT_INFO ──────────────────────────────────────────────
    // PATIENT_INFO|patientId  (doctors only)
    private String handlePatientInfo(String[] p) {
        if (p.length < 2) return "ERROR|PATIENT_INFO requires patientId";
        String patientId = p[1].trim();

        Optional<Patient> opt = HospitalServer.patients.get(patientId);
        if (opt.isEmpty()) return "ERROR|Patient not found: " + patientId;

        Patient pt = opt.get();
        return "PATIENT_INFO_OK|" + pt.getId() + "|" + pt.getName() + "|"
               + pt.getAge() + "|" + pt.getBloodType() + "|" + pt.getMedicalHistory();
    }

    // ── LOGOUT ────────────────────────────────────────────────────
    private String handleLogout() {
        String name = (loggedInUser != null) ? loggedInUser.getName() : "Guest";
        loggedInUser = null;
        return "LOGOUT_OK|Goodbye, " + name;
    }

    // ── Validation helpers ────────────────────────────────────────

    private boolean isValidDate(String date) {
        // Expects YYYY-MM-DD
        return date.matches("\\d{4}-\\d{2}-\\d{2}");
    }

    private boolean isValidTime(String time) {
        // Expects HH:MM
        return time.matches("\\d{2}:\\d{2}");
    }

    // ── Cleanup ───────────────────────────────────────────────────
    private void closeResources() {
        try {
            if (in     != null) in.close();
            if (out    != null) out.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            System.err.println("[HANDLER] Error closing resources: " + e.getMessage());
        }
        System.out.println("[HANDLER] Connection closed.");
    }
}