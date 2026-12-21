package management.records;

import interfaces.Record;

import java.time.LocalDateTime;

public class Prescription implements Record {
    Prescription(){}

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
