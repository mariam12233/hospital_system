package common;

/**
 * Represents a medical prescription.
 * Demonstrates encapsulation and implements Manageable.
 */
public class Prescription implements Manageable {

    private String prescriptionId;
    private String appointmentId;
    private String patientId;
    private String doctorId;
    private String medication;
    private String dosage;
    private String duration;
    private String notes;
    private String issuedDate;

    public Prescription(String prescriptionId, String appointmentId,
                        String patientId, String doctorId,
                        String medication, String dosage,
                        String duration, String notes, String issuedDate) {
        this.prescriptionId = prescriptionId;
        this.appointmentId  = appointmentId;
        this.patientId      = patientId;
        this.doctorId       = doctorId;
        this.medication     = medication;
        this.dosage         = dosage;
        this.duration       = duration;
        this.notes          = notes;
        this.issuedDate     = issuedDate;
    }

    // ── Getters ───────────────────────────────────────────────────
    public String getPrescriptionId() { return prescriptionId; }
    public String getAppointmentId()  { return appointmentId; }
    public String getPatientId()      { return patientId; }
    public String getDoctorId()       { return doctorId; }
    public String getMedication()     { return medication; }
    public String getDosage()         { return dosage; }
    public String getDuration()       { return duration; }
    public String getNotes()          { return notes; }
    public String getIssuedDate()     { return issuedDate; }

    // ── Manageable interface ──────────────────────────────────────
    @Override
    public String getInfo() {
        return String.format(
            "Rx[%s] Appt:%s Patient:%s Doctor:%s | %s %s for %s | Notes: %s | Date: %s",
            prescriptionId, appointmentId, patientId, doctorId,
            medication, dosage, duration, notes, issuedDate
        );
    }

    @Override
    public String toCSV() {
        return String.join(",",
            prescriptionId, appointmentId, patientId, doctorId,
            medication.replace(",", ";"), dosage, duration,
            notes.replace(",", ";"), issuedDate
        );
    }

    @Override
    public boolean isValid() {
        return prescriptionId != null && patientId != null
            && medication != null && !medication.trim().isEmpty();
    }

    public static Prescription fromCSV(String line) {
        String[] p = line.split(",", 9);
        return new Prescription(p[0], p[1], p[2], p[3],
                                p[4].replace(";", ","), p[5], p[6],
                                p[7].replace(";", ","), p[8]);
    }

    @Override
    public String toString() { return getInfo(); }
}