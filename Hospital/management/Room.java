package management;

import interfaces.ID;

import java.util.List;

public class Room implements ID {
    private int id;
    public boolean isAvailable;
    private String roomNumber;
    private int capacity;
    private List<Admission> activeAdmissions;
    private boolean underMaintenance;
    Room(){}
    public boolean isFull() {
        return false;
    }

    public int getAvailableBeds() {
        return 0;
    }

    public void assignAdmission(Admission admission) {

    }

    public void removeAdmission(String admissionId) {

    }

    @Override
    public int getID() {
        return id;
    }
}
