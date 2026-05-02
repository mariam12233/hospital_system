package common;

/**
 * Patient extends Person – demonstrates inheritance.
 */
public class Patient extends Person {

    private int    age;
    private String bloodType;
    private String medicalHistory; // brief history

    public Patient(String id, String name, String email,
                   String password, int age, String bloodType, String medicalHistory) {
        super(id, name, email, password, "PATIENT");
        this.age            = age;
        this.bloodType      = bloodType;
        this.medicalHistory = medicalHistory;
    }

    // ── Getters / Setters ─────────────────────────────────────────
    public int    getAge()            { return age; }
    public String getBloodType()      { return bloodType; }
    public String getMedicalHistory() { return medicalHistory; }

    public void setAge(int age)                        { this.age            = age; }
    public void setBloodType(String bloodType)         { this.bloodType      = bloodType; }
    public void setMedicalHistory(String history)      { this.medicalHistory = history; }

    // ── Polymorphic override ──────────────────────────────────────
    @Override
    public String getInfo() {
        return String.format(
            "[PATIENT] ID: %s | Name: %s | Email: %s | Age: %d | Blood: %s | History: %s",
            getId(), getName(), getEmail(), age, bloodType, medicalHistory
        );
    }

    // CSV format: id,name,email,password,PATIENT,age,bloodType,medicalHistory
    @Override
    public String toCSV() {
        return String.join(",",
            getId(), getName(), getEmail(), getPassword(),
            "PATIENT", String.valueOf(age), bloodType,
            medicalHistory.replace(",", ";")
        );
    }

    /** Build a Patient from a CSV line. */
    public static Patient fromCSV(String line) {
        String[] p = line.split(",", 8);
        return new Patient(p[0], p[1], p[2], p[3],
                           Integer.parseInt(p[5]), p[6],
                           p[7].replace(";", ","));
    }
}