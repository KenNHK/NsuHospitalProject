package people;

import java.time.*;
import java.util.*;
import static storage.Checks.*;
import management.Admission;
import management.records.Appointment;
import management.records.MedicalRecord;

public final class Patient extends Person {
    private static final long serialVersionUID = 1L;
    private String emergencyContact;

    public Patient(String id, String name, String emergencyContact) {
        super(id, name);
        this.emergencyContact = text(emergencyContact, "emergencyContact");
    }

    public String getEmergencyContact() { return emergencyContact; }

    @Override
    public String getRole() { return "Patient"; }

    private final ArrayList<Appointment> appointments = new ArrayList<>();

    public List<Appointment> getAppointments() { return List.copyOf(appointments); }

    public void addAppointment(Appointment appointment) {
        if (appointment.getPatient() != this || appointments.contains(appointment))
            throw new IllegalArgumentException("Incorrect or duplicate appointment");
        appointments.add(appointment);
    }

    private final LocalDate registrationDate = LocalDate.now();
    private final MedicalRecord medicalRecord = new MedicalRecord("MR-" + getID(), this);
    private final ArrayList<Admission> admissions = new ArrayList<>();

    public LocalDate getRegistrationDate() { return registrationDate; }
    public MedicalRecord getMedicalRecord() { return medicalRecord; }
    public void updateEmergencyContact(String contact) { emergencyContact = text(contact, "contact"); }

    public void addAdmission(Admission admission) {
        if (admission.getPatient() != this || !admission.isActive() || isAdmitted())
            throw new IllegalStateException("Invalid admission");
        admissions.add(admission);
    }

    public boolean isAdmitted() { return admissions.stream().anyMatch(Admission::isActive); }
    public List<Admission> getAdmissionHistory() { return List.copyOf(admissions); }
}
