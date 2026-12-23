package management.records;

import people.Patient;
import storage.StoreItem;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Objects;
import static storage.Checks.text;

// Patient medical record (allergies, diagnoses, notes, prescriptions)
public final class MedicalRecord extends StoreItem {
    private static final long serialVersionUID = 1L;

    private final Patient patient;
    private final ArrayList<String> notes = new ArrayList<String>();
    private final ArrayList<String> allergies = new ArrayList<String>();
    private final ArrayList<String> diagnoses = new ArrayList<String>();
    private final ArrayList<Prescription> prescriptions = new ArrayList<Prescription>();
    private LocalDateTime lastUpdated = getCreatedAt();

    public MedicalRecord(String id, Patient patient) {
        super(id);
        this.patient = Objects.requireNonNull(patient);
    }


    public Patient getPatient() {
        return patient;
    }


    // Shared list entry helper with timestamp update
    private void append(ArrayList<String> entries, String value) {
        entries.add(text(value, "entry"));
        lastUpdated = LocalDateTime.now();
    }


    public void addClinicalNote(String note) {
        append(notes, note);
    }


    public void addDiagnosis(String diagnosis) {
        append(diagnoses, diagnosis);
    }


    public void addAllergy(String allergy) {
        append(allergies, allergy);
    }


    public ArrayList<String> getClinicalNotes() {
        return new ArrayList<String>(notes);
    }


    public ArrayList<String> getDiagnoses() {
        return new ArrayList<String>(diagnoses);
    }


    public ArrayList<String> getAllergies() {
        return new ArrayList<String>(allergies);
    }


    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }


    // Prescription attachment with duplicate check
    public void addPrescription(Prescription rx) {
        if (rx == null || rx.getPatient() != patient) {
            throw new IllegalArgumentException("Wrong patient or empty prescription");
        }

        for (int i = 0; i < prescriptions.size(); i++) {
            if (prescriptions.get(i).getID().equals(rx.getID())) {
                throw new IllegalArgumentException("Duplicate prescription");
            }
        }

        prescriptions.add(rx);
        lastUpdated = LocalDateTime.now();
    }


    public ArrayList<Prescription> getPrescriptions() {
        return new ArrayList<Prescription>(prescriptions);
    }


    @Override
    public String getSummary() {
        return getID() + " - " + prescriptions.size() + " prescriptions";
    }
}
