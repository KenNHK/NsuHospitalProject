package management.records;

import interfaces.Record;

import java.time.LocalDateTime;

public class MedicalRecord implements Record {
    MedicalRecord(){}

    @Override
    public int getID() {
        return 1;
    }

    @Override
    public LocalDateTime getCreatedAt() {
        return null;
    }

    @Override
    public String getSummary() {
        return "Summery";
    }
}
