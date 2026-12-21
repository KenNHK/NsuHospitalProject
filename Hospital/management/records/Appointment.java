package management.records;

import interfaces.ID;
import interfaces.Record;

public class Appointment implements ID, Record {
    Appointment(){}
    @Override
    public String getID() {
        return "id";
    }
}
