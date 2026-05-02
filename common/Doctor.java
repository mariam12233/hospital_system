package common;

/**
 * Doctor extends Person – demonstrates inheritance.
 */
public class Doctor extends Person {

    private String specialization;
    private String schedule;       // e.g. "Mon-Wed 09:00-17:00"
    private double consultationFee;

    public Doctor(String id, String name, String email,
                  String password, String specialization,
                  String schedule, double consultationFee) {
        super(id, name, email, password, "DOCTOR");
        this.specialization  = specialization;
        this.schedule        = schedule;
        this.consultationFee = consultationFee;
    }

    // ── Getters / Setters ─────────────────────────────────────────
    public String getSpecialization()  { return specialization; }
    public String getSchedule()        { return schedule; }
    public double getConsultationFee() { return consultationFee; }

    public void setSpecialization(String s)    { this.specialization  = s; }
    public void setSchedule(String s)          { this.schedule        = s; }
    public void setConsultationFee(double fee) { this.consultationFee = fee; }

    // ── Polymorphic override ──────────────────────────────────────
    @Override
    public String getInfo() {
        return String.format(
            "[DOCTOR]  ID: %s | Name: Dr. %s | Email: %s | Spec: %s | Schedule: %s | Fee: $%.2f",
            getId(), getName(), getEmail(), specialization, schedule, consultationFee
        );
    }

    // CSV: id,name,email,password,DOCTOR,specialization,schedule,consultationFee
    @Override
    public String toCSV() {
        return String.join(",",
            getId(), getName(), getEmail(), getPassword(),
            "DOCTOR", specialization,
            schedule.replace(",", ";"),
            String.valueOf(consultationFee)
        );
    }

    /** Build a Doctor from a CSV line. */
    public static Doctor fromCSV(String line) {
        String[] p = line.split(",", 8);
        return new Doctor(p[0], p[1], p[2], p[3],
                          p[5], p[6].replace(";", ","),
                          Double.parseDouble(p[7]));
    }
}