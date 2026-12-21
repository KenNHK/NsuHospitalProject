package management.records;

import interfaces.Record;

import java.time.LocalDateTime;

public class PrescriptionItem extends Prescription{
    PrescriptionItem(){}

    @Override
    public int getID() {
        return 0;
    }

    @Override
    public LocalDateTime getCreatedAt() {
        return null;
    }

    @Override
    public String getSummary() {
        return null;
    }
}
