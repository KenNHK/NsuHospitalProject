package management.records;

import interfaces.ID;
import java.io.Serializable;
import static storage.Checks.*;

// Single prescription medicine item
public class PrescriptionItem implements ID, Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String medicineName;
    private final String dosage;
    private final String frequency;
    private final int durationDays;
    private final String instructions;

    public PrescriptionItem(String id, String medicineName, String dosage,
                            String frequency, int durationDays, String instructions) {
        this.id = text(id, "Item ID");
        this.medicineName = text(medicineName, "Medicine name");
        this.dosage = text(dosage, "Dosage");
        this.frequency = text(frequency, "Frequency");
        this.durationDays = positive(durationDays);
        this.instructions = text(instructions, "Instructions");
    }


    public String getID() {
        return id;
    }


    public String getMedicineName() {
        return medicineName;
    }


    public String getDosage() {
        return dosage;
    }


    public String getFrequency() {
        return frequency;
    }


    public int getDurationDays() {
        return durationDays;
    }


    public String getInstructions() {
        return instructions;
    }
}
