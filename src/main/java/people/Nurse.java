package people;

import storage.RecordList;
import java.util.ArrayList;
import static storage.Checks.text;

/*
 * Nurse staff role caring for assigned admitted patients.
 * Uses a generic RecordList<Patient> so the same patient cannot be
 * assigned to the same nurse twice.
 */
public class Nurse extends Staff {
    private static final long serialVersionUID = 1L;

    private String qualification;
    private final String registrationNumber;
    private final RecordList<Patient> assignedPatients = new RecordList<Patient>();

    public Nurse(String id, String name, String qualification, String registrationNumber) {
        super(id, name);
        this.qualification = text(qualification, "Qualification");
        this.registrationNumber = text(registrationNumber, "Registration number");
    }


    public String getQualification() {
        return qualification;
    }


    public void setQualification(String value) {
        qualification = text(value, "Qualification");
    }


    public String getRegistrationNumber() {
        return registrationNumber;
    }


    @Override
    public String getRole() {
        return "Nurse";
    }


    // Patient assignment (active nurses only)
    public void assignPatient(Patient patient) {
        if (!isActive()) {
            throw new IllegalStateException("Nurse is unavailable");
        }

        if (!assignedPatients.add(patient)) {
            throw new IllegalStateException("Patient already assigned");
        }
    }


    public void removePatient(Patient patient) {
        if (patient != null) {
            assignedPatients.removeById(patient.getID());
        }
    }


    public ArrayList<Patient> getAssignedPatients() {
        return assignedPatients.getAll();
    }


    public int getPatientCount() {
        return assignedPatients.size();
    }
}
