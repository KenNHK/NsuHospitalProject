package management;

import interfaces.ID;
import people.Doctor;
import people.Nurse;
import people.Staff;

import java.util.List;

public class Department extends Hospital implements ID {
    private String id;
    private String name;
    private Doctor departmentHead;
    private List<Staff> staffMembers;
    private List<Room> rooms;

    Department(String id) {
        super(id);
    }

    public void assignHead(Doctor doctor) {

    }

    public void addStaff(Staff staff) {

    }

    public void removeStaff(String staffId) {

    }

    public void addRoom(Room room) {

    }

    public Room findRoom(String roomId) {
        return null;
    }

    public List<Doctor> getDoctors() {
        return null;
    }

    public List<Nurse> getNurses() {
        return null;
    }

    public List<Room> getAvailableRooms() {
        return null;
    }

    public int getStaffCount() {
        return 0;
    }

    @Override
    public int getID() {
        return 1;
    }
}
