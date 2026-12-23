package management;

import interfaces.ID;
import people.Doctor;
import storage.RecordList;
import java.io.Serializable;
import java.util.ArrayList;
import static storage.Checks.text;

/*
 * Hospital department grouping rooms and an optional head doctor.
 * Ensures every room inside the department has a unique ID and number.
 * The head doctor must be active and assigned to this same department.
 */
public class Department implements ID, Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String name;
    private final RecordList<Room> rooms = new RecordList<Room>();
    private Doctor head;

    public Department(String id, String name) {
        this.id = text(id, "id");
        this.name = text(name, "name");
    }


    @Override
    public String getID() {
        return id;
    }


    public String getName() {
        return name;
    }


    // Department head assignment
    public void assignHead(Doctor doctor) {
        if (doctor == null || doctor.getDepartment() != this || !doctor.isActive()) {
            throw new IllegalArgumentException("Choose an active doctor from this department");
        }

        head = doctor;
    }


    public Doctor getHead() {
        if (head != null && head.isActive() && head.getDepartment() == this) {
            return head;
        }

        return null;
    }


    // Room addition with unique ID and number check
    public void addRoom(Room room) {
        if (rooms.containsIdIgnoreCase(room.getID())) {
            throw new IllegalArgumentException("Duplicate room ID");
        }

        ArrayList<Room> existing = rooms.getAll();
        for (int i = 0; i < existing.size(); i++) {
            if (existing.get(i).getRoomNumber().equalsIgnoreCase(room.getRoomNumber())) {
                throw new IllegalArgumentException("Room number already used in this department");
            }
        }

        rooms.add(room);
    }


    public Room findRoom(String id) {
        return rooms.findByIdIgnoreCase(id);
    }


    public ArrayList<Room> getRooms() {
        return rooms.getAll();
    }


    // Available rooms list
    public ArrayList<Room> getAvailableRooms() {
        ArrayList<Room> available = new ArrayList<Room>();
        ArrayList<Room> all = rooms.getAll();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).isAvailable()) {
                available.add(all.get(i));
            }
        }

        return available;
    }
}
