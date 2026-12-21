package storage;

import interfaces.Record;

import java.time.LocalDateTime;

public class StoreItem implements Record {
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
        return null;
    }
}
