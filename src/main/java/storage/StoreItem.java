package storage;

import java.io.Serializable;
import java.time.*;
import static storage.Checks.*;

// Base stored record (ID and creation timestamp)
public abstract class StoreItem implements interfaces.Record, Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final LocalDateTime createdAt = LocalDateTime.now();

    protected StoreItem(String id) {
        this.id = text(id, "id");
    }


    public String getID() {
        return id;
    }


    @Override
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }


    // Short summary hook for subclasses
    @Override
    public abstract String getSummary();
}
