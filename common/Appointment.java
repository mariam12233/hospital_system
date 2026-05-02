package common;

/**
 * Represents a hospital appointment.
 * Demonstrates encapsulation and implements Manageable.
 */
public class Appointment implements Manageable {

    public enum Status { PENDING, CONFIRMED, CANCELLED, COMPLETED }

    private String appointmentId;
    private String patientId;
    private String doctorId;
    private String date;        // "YYYY-MM-DD"
    private String time;        // "HH:MM"
    private String reason;
    private Status status;

    public Appointment(String appointmentId, String patientId, String doctorId,
                       String date, String time, String reason, Status status) {
        this.appointmentId = appointmentId;
        this.patientId     = patientId;
        this.doctorId      = doctorId;
        this.date          = date;
        this.time          = time;
        this.reason        = reason;
        this.status        = status;
    }

    // ── Getters / Setters ─────────────────────────────────────────
    public String getAppointmentId() { return appointmentId; }
    public String getPatientId()     { return patientId; }
    public String getDoctorId()      { return doctorId; }
    public String getDate()          { return date; }
    public String getTime()          { return time; }
    public String getReason()        { return reason; }
    public Status getStatus()        { return status; }

    public void setStatus(Status status) { this.status = status; }
    public void setDate(String date)     { this.date   = date; }
    public void setTime(String time)     { this.time   = time; }

    // ── Manageable interface ──────────────────────────────────────
    @Override
    public String getInfo() {
        return String.format(
            "Appointment[%s] Patient:%s Doctor:%s Date:%s %s Reason:%s Status:%s",
            appointmentId, patientId, doctorId, date, time, reason, status
        );
    }

    @Override
    public String toCSV() {
        return String.join(",",
            appointmentId, patientId, doctorId,
            date, time, reason.replace(",", ";"), status.name()
        );
    }

    @Override
    public boolean isValid() {
        return appointmentId != null && patientId != null
            && doctorId != null && date != null && time != null;
    }

    public static Appointment fromCSV(String line) {
        String[] p = line.split(",", 7);
        return new Appointment(p[0], p[1], p[2], p[3], p[4],
                               p[5].replace(";", ","),
                               Status.valueOf(p[6]));
    }

    @Override
    public String toString() { return getInfo(); }
}