package management.records;

import people.Doctor;
import people.Patient;
import storage.RecordList;
import storage.StoreItem;
import java.util.ArrayList;
import java.util.Objects;
import static storage.Checks.text;

// Doctor prescription record
public class Prescription extends StoreItem {
    private static final long serialVersionUID = 1L;

    private final Patient patient;
    private final Doctor doctor;
    private final String instructions;
    private final RecordList<PrescriptionItem> items = new RecordList<PrescriptionItem>();

    public Prescription(String id, Patient patient, Doctor doctor, String instructions) {
        super(id);
        this.patient = Objects.requireNonNull(patient);
        this.doctor = Objects.requireNonNull(doctor);
        this.instructions = text(instructions, "instructions");
    }


    public Patient getPatient() {
        return patient;
    }


    public Doctor getDoctor() {
        return doctor;
    }


    public String getInstructions() {
        return instructions;
    }


    public void addItem(PrescriptionItem item) {
        if (!items.add(item)) {
            throw new IllegalArgumentException("Duplicate item");
        }
    }


    public void removeItem(String itemId) {
        items.removeById(itemId);
    }


    public ArrayList<PrescriptionItem> getItems() {
        return items.getAll();
    }


    public int getItemCount() {
        return items.size();
    }


    @Override
    public String getSummary() {
        return getID() + " - " + items.size() + " items";
    }
}
