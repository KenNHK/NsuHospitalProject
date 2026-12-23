package management;

import interfaces.ID;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Locale;
import static storage.Checks.money;
import static storage.Checks.positive;
import static storage.Checks.text;

/*
 * Hospital room tracking bed capacity, daily charge, room type, and active stays.
 * Rooms under maintenance report 0 available beds. Neither room type nor
 * maintenance mode can be changed while a patient is currently inside.
 */
public class Room implements ID, Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String roomNumber;
    private final int capacity;
    private double dailyCharge;
    private String type = "GENERAL";
    private boolean underMaintenance;
    private final ArrayList<Admission> active = new ArrayList<Admission>();

    public Room(String id, String roomNumber, int capacity, double dailyCharge) {
        this.id = text(id, "Room ID");
        this.roomNumber = text(roomNumber, "Room number");
        this.capacity = positive(capacity);
        this.dailyCharge = money(dailyCharge);
    }


    @Override
    public String getID() {
        return id;
    }


    public String getRoomNumber() {
        return roomNumber;
    }


    public int getCapacity() {
        return capacity;
    }


    public double getDailyCharge() {
        return dailyCharge;
    }


    public String getType() {
        return type;
    }


    // Room type change (only when empty)
    public void setType(String value) {
        if (!active.isEmpty()) {
            throw new IllegalStateException("Room is occupied");
        }

        type = text(value, "Room type").toUpperCase(Locale.ROOT);
    }


    public void setDailyCharge(double rate) {
        dailyCharge = money(rate);
    }


    public boolean isFull() {
        return active.size() == capacity;
    }


    public boolean isAvailable() {
        return getAvailableBeds() > 0;
    }


    // Available bed count (0 under maintenance)
    public int getAvailableBeds() {
        if (underMaintenance) {
            return 0;
        }

        return capacity - active.size();
    }


    public boolean isUnderMaintenance() {
        return underMaintenance;
    }


    public void setUnderMaintenance(boolean value) {
        if (value && !active.isEmpty()) {
            throw new IllegalStateException("Room is occupied");
        }

        underMaintenance = value;
    }


    void occupy(Admission admission) {
        active.add(admission);
    }


    void release(Admission admission) {
        active.remove(admission);
    }


    public ArrayList<Admission> getActiveAdmissions() {
        return new ArrayList<Admission>(active);
    }
}
