package people;

import management.Admission;
import management.records.Appointment;
import management.records.MedicalRecord;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import static storage.Checks.text;

/*
 * Patient/User account (IDs start at 50000).
 * Stores birth date, blood group, emergency contact, visits, admissions,
 * and owns one personal MedicalRecord created automatically with ID "MR-" + ID.
 */
public final class Patient extends Person {
    private static final long serialVersionUID = 1L;

    public static final String[] BLOOD_GROUPS = {
        "Unknown", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"
    };

    private String emergencyContact;
    private LocalDate dateOfBirth;
    private String bloodGroup = "Unknown";
    private final ArrayList<Appointment> appointments = new ArrayList<Appointment>();
    private final LocalDate registrationDate = LocalDate.now();
    private final MedicalRecord medicalRecord = new MedicalRecord("MR-" + getID(), this);
    private final ArrayList<Admission> admissions = new ArrayList<Admission>();

    public Patient(String id, String name, String emergencyContact) {
        super(id, name);
        this.emergencyContact = text(emergencyContact, "Emergency contact");
    }


    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }


    public String getBloodGroup() {
        return bloodGroup;
    }


    // Age calculation from date of birth (-1 if unset)
    public int getAge() {
        if (dateOfBirth == null) {
            return -1;
        }

        return Period.between(dateOfBirth, LocalDate.now()).getYears();
    }


    public void setDateOfBirth(LocalDate date) {
        if (date == null || date.isAfter(LocalDate.now()) || date.getYear() < 1900) {
            throw new IllegalArgumentException("Enter a valid birth date (1900 to today)");
        }

        dateOfBirth = date;
    }


    // Blood group validation against allowed values
    public void setBloodGroup(String group) {
        if (group == null) {
            throw new IllegalArgumentException("Invalid blood group");
        }

        String trimmed = group.strip().toUpperCase();
        for (int i = 0; i < BLOOD_GROUPS.length; i++) {
            if (BLOOD_GROUPS[i].equalsIgnoreCase(trimmed)) {
                bloodGroup = BLOOD_GROUPS[i];
                return;
            }
        }

        throw new IllegalArgumentException("Invalid blood group");
    }


    public String getEmergencyContact() {
        return emergencyContact;
    }


    @Override
    public String getRole() {
        return "Patient";
    }


    public ArrayList<Appointment> getAppointments() {
        return new ArrayList<Appointment>(appointments);
    }


    public void addAppointment(Appointment appointment) {
        if (appointment.getPatient() != this || appointments.contains(appointment)) {
            throw new IllegalArgumentException("Incorrect or duplicate appointment");
        }

        appointments.add(appointment);
    }


    public LocalDate getRegistrationDate() {
        return registrationDate;
    }


    public MedicalRecord getMedicalRecord() {
        return medicalRecord;
    }


    public void updateEmergencyContact(String contact) {
        emergencyContact = text(contact, "Emergency contact");
    }


    // New admission link
    public void addAdmission(Admission admission) {
        if (admission.getPatient() != this || !admission.isActive() || isAdmitted()) {
            throw new IllegalStateException("Invalid admission");
        }

        admissions.add(admission);
    }


    // Active stay status check
    public boolean isAdmitted() {
        for (int i = 0; i < admissions.size(); i++) {
            if (admissions.get(i).isActive()) {
                return true;
            }
        }

        return false;
    }


    public ArrayList<Admission> getAdmissionHistory() {
        return new ArrayList<Admission>(admissions);
    }
}
